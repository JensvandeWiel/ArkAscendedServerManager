// QA-only AsaApi verification probe.
//
// This plugin is data-driven: configuration options and hooks are not hard-coded
// per option. Unless AASM_VERIFY_PROBE_NONCE is set it stays completely inert.
//
// When enabled it:
//   - writes JSONL events to AASM_VERIFY_PROBE_OUT
//     (default <cwdir>/logs/aasm_probe.jsonl);
//   - reflects UClass properties generically for GameMode/GameState/UserSettings;
//   - reads hook descriptors from AASM_VERIFY_PROBE_HOOKS (JSON array);
//   - exposes `aasm.probe <nonce> ping|dump|reflect|invoke ...` over RCON.
//
// Supported generic hook signatures:
//   object, object_float, object_double, object_int, object_bool

#include <API/ARK/Ark.h>
#include <API/ARK/Globals.h>
#include <ICommands.h>
#include <IHooks.h>
#include <Tools.h>
#include <json.hpp>

#include <algorithm>
#include <array>
#include <atomic>
#include <chrono>
#include <cctype>
#include <cstdint>
#include <cstdlib>
#include <cstring>
#include <filesystem>
#include <fstream>
#include <mutex>
#include <sstream>
#include <string>
#include <vector>
#include <unordered_map>

#include <windows.h>

namespace
{
	constexpr const char* kPluginName = "AasmVerificationProbe";
	constexpr const char* kPluginVersion = "0.3.0";
	constexpr int kSchemaVersion = 2;
	constexpr int kMaxHookSlots = 16;

	enum Signature : int
	{
		SIG_OBJECT = 0,
		SIG_OBJECT_FLOAT = 1,
		SIG_OBJECT_INT = 2,
		SIG_OBJECT_BOOL = 3,
		SIG_OBJECT_RET_FLOAT = 4,
		SIG_OBJECT_OBJECT_RET_FLOAT = 5,
		SIG_OBJECT_INT_RET_FLOAT = 6,
		SIG_OBJECT_OBJECT_RET_INT = 7,
		SIG_OBJECT_FLOAT_POINTER = 8,
		SIG_OBJECT_DOUBLE = 9,
		SIG_OBJECT_CLASS_RET_FLOAT = 10,
		SIG_OBJECT_FNAME_RET_FLOAT = 11,
		SIG_OBJECT_RET_INT = 12,
		SIG_COUNT = 13,
	};

	struct NativeFieldDescriptor
	{
		const char* object_label;
		const char* class_name;
		const char* field_name;
		const char* property_type;
		int array_dim;
		const char* cache_key;
	};

#include "AasmNativeFields.inc"

	bool g_enabled = false;
	std::string g_nonce;
	std::filesystem::path g_output_path;
	std::mutex g_output_mutex;
	std::mutex g_native_cache_mutex;

	std::string get_env(const char* name)
	{
		char* buffer = nullptr;
		size_t size = 0;
		if (_dupenv_s(&buffer, &size, name) != 0 || buffer == nullptr)
			return {};
		std::string value(buffer);
		std::free(buffer);
		return value;
	}

	long long now_ms()
	{
		using namespace std::chrono;
		return duration_cast<milliseconds>(system_clock::now().time_since_epoch()).count();
	}

	std::string redact_sensitive_text(std::string text)
	{
		static const char* sensitive_keys[] = {
			"ServerAdminPassword=", "ServerPassword=", "AdminPassword=",
			"RCONPassword=", "Password=", "password=",
			"Token=", "token=", "Secret=", "secret=",
			"AccessKey=", "accesskey=", "ApiKey=", "apiKey=", "apikey=",
		};
		for (const char* key : sensitive_keys)
		{
			size_t search_from = 0;
			while (true)
			{
				const size_t position = text.find(key, search_from);
				if (position == std::string::npos)
					break;
				const size_t value_start = position + std::strlen(key);
				const size_t value_end = text.find_first_of("?& \t\r\n\"'", value_start);
				const size_t length = (value_end == std::string::npos ? text.size() : value_end) - value_start;
				text.replace(value_start, length, "***");
				search_from = value_start + 3;
			}
		}
		return text;
	}

	void write_event(const nlohmann::json& event)
	{
		if (!g_enabled || g_output_path.empty())
			return;

		std::lock_guard<std::mutex> lock(g_output_mutex);
		std::error_code error;
		const auto parent = g_output_path.parent_path();
		if (!parent.empty())
			std::filesystem::create_directories(parent, error);

		std::ofstream output(g_output_path, std::ios::app);
		if (!output)
			return;
		output << event.dump() << '\n';
		output.flush();
	}

	std::string to_lower_ascii(std::string value)
	{
		std::transform(value.begin(), value.end(), value.begin(),
			[](unsigned char ch) { return static_cast<char>(std::tolower(ch)); });
		return value;
	}

	std::string strip_underscores(std::string value)
	{
		value.erase(std::remove(value.begin(), value.end(), '_'), value.end());
		return value;
	}

	std::string normalized_property_name(const std::string& raw)
	{
		std::string value = raw;
		if (value.size() > 1 && value[0] == 'b' && std::isupper(static_cast<unsigned char>(value[1])))
			value.erase(value.begin());
		return to_lower_ascii(strip_underscores(value));
	}

	std::string normalized_option_name(const std::string& raw)
	{
		return to_lower_ascii(strip_underscores(raw));
	}

	std::string fname_to_std(const FName& name)
	{
		const FString text = name.ToString();
		return text.ToStringUTF8();
	}

	std::string fstring_to_std(const FString& text)
	{
		return text.ToStringUTF8();
	}

	UObjectBase* game_mode_object()
	{
		return static_cast<UObjectBase*>(AsaApi::GetApiUtils().GetShooterGameMode());
	}

	UObjectBase* game_state_object()
	{
		auto* world = AsaApi::GetApiUtils().GetWorld();
		if (world == nullptr)
			return nullptr;
		auto* state = world->GameStateField().Get();
		return static_cast<UObjectBase*>(state);
	}

	UObjectBase* user_settings_object()
	{
		return static_cast<UObjectBase*>(UShooterGameUserSettings::GetUserSettings());
	}

	std::string class_name_of(const UObjectBase* object)
	{
		if (object == nullptr)
			return {};
		auto* cls = const_cast<UObjectBase*>(object)->ClassPrivateField();
		return cls != nullptr ? fname_to_std(cls->NamePrivateField()) : std::string{};
	}

	std::string uclass_name(UClass* cls)
	{
		if (cls == nullptr)
			return {};
		return fname_to_std(reinterpret_cast<UObjectBase*>(cls)->NamePrivateField());
	}

	std::string property_type_name(const FProperty* property)
	{
		auto* field_class = const_cast<FProperty*>(property)->ClassPrivateField();
		return field_class != nullptr ? fname_to_std(field_class->NameField()) : std::string("Unknown");
	}

	bool is_simple_property_type(const std::string& type_name)
	{
		return type_name == "BoolProperty"
			|| type_name == "FloatProperty"
			|| type_name == "DoubleProperty"
			|| type_name == "IntProperty"
			|| type_name == "Int8Property"
			|| type_name == "Int16Property"
			|| type_name == "Int64Property"
			|| type_name == "UInt16Property"
			|| type_name == "UInt32Property"
			|| type_name == "UInt64Property"
			|| type_name == "ByteProperty"
			|| type_name == "StrProperty"
			|| type_name == "NameProperty"
			|| type_name == "EnumProperty";
	}

	bool extract_text_at(FProperty* property, UObjectBase* object, int element_index, std::string& out)
	{
		const int array_dim = property->ArrayDimField();
		if (element_index < 0 || (array_dim > 1 && element_index >= array_dim))
			return false;
		const char* base =
			reinterpret_cast<const char*>(object) + property->Offset_InternalField();
		const void* address = base + static_cast<size_t>(element_index) * property->ElementSizeField();
		FString value;
		bool ok = false;
		try
		{
			ok = property->ExportText_Direct(
				&value,
				address,
				nullptr,
				reinterpret_cast<UObject*>(object),
				0,
				nullptr);
		}
		catch (...)
		{
			return false;
		}
		if (!ok)
			return false;
		out = fstring_to_std(value);
		if (out.size() > 2048)
			out.resize(2048);
		return true;
	}

	bool extract_text(FProperty* property, UObjectBase* object, std::string& out)
	{
		return extract_text_at(property, object, 0, out);
	}

	nlohmann::json parse_exported_value(const std::string& type_name, const std::string& raw)
	{
		const std::string lower = to_lower_ascii(raw);
		if (type_name == "BoolProperty")
		{
			if (lower == "true" || raw == "1")
				return true;
			if (lower == "false" || raw == "0")
				return false;
			return raw;
		}
		if (type_name == "FloatProperty" || type_name == "DoubleProperty")
		{
			char* end = nullptr;
			const double number = std::strtod(raw.c_str(), &end);
			if (end != raw.c_str() && end != nullptr && *end == '\0')
				return number;
			return raw;
		}
		const bool integer_type = type_name.find("Int") != std::string::npos ||
			type_name == "ByteProperty";
		if (integer_type)
		{
			char* end = nullptr;
			const long long number = std::strtoll(raw.c_str(), &end, 10);
			if (end != raw.c_str() && end != nullptr && *end == '\0')
				return number;
			return redact_sensitive_text(raw);
		}
		if (type_name == "StrProperty" || type_name == "NameProperty")
			return redact_sensitive_text(raw);
		return raw;
	}

	bool read_bool_property(FProperty* property, const void* address)
	{
		try
		{
			const auto field_size_ptr = reinterpret_cast<const uint8_t*>(
				GetAddress(property, "FBoolProperty.FieldSize"));
			const auto byte_offset_ptr = reinterpret_cast<const uint8_t*>(
				GetAddress(property, "FBoolProperty.ByteOffset"));
			const auto byte_mask_ptr = reinterpret_cast<const uint8_t*>(
				GetAddress(property, "FBoolProperty.ByteMask"));
			const auto field_mask_ptr = reinterpret_cast<const uint8_t*>(
				GetAddress(property, "FBoolProperty.FieldMask"));
			const uint8_t field_size = *field_size_ptr;
			const uint8_t byte_offset = *byte_offset_ptr;
			const uint8_t byte_mask = *byte_mask_ptr;
			const uint8_t field_mask = *field_mask_ptr;
			const char* base = static_cast<const char*>(address);
			if (field_size <= 1)
				return (static_cast<uint8_t>(base[byte_offset]) & byte_mask) != 0;
			uint32_t value = 0;
			std::memcpy(&value, base + byte_offset, sizeof(value));
			return (value & field_mask) != 0;
		}
		catch (...)
		{
			return false;
		}
	}

	nlohmann::json read_scalar_at(FProperty* property, const void* address, const std::string& type_name)
	{
		try
		{
			if (type_name == "BoolProperty")
				return read_bool_property(property, address);
			if (type_name == "FloatProperty")
				return *reinterpret_cast<const float*>(address);
			if (type_name == "DoubleProperty")
				return *reinterpret_cast<const double*>(address);
			if (type_name == "IntProperty")
				return *reinterpret_cast<const int32_t*>(address);
			if (type_name == "Int8Property")
				return static_cast<int>(*reinterpret_cast<const int8_t*>(address));
			if (type_name == "Int16Property")
				return static_cast<int>(*reinterpret_cast<const int16_t*>(address));
			if (type_name == "Int64Property")
				return static_cast<long long>(*reinterpret_cast<const int64_t*>(address));
			if (type_name == "UInt16Property")
				return static_cast<unsigned int>(*reinterpret_cast<const uint16_t*>(address));
			if (type_name == "UInt32Property")
				return static_cast<unsigned long long>(*reinterpret_cast<const uint32_t*>(address));
			if (type_name == "UInt64Property")
				return static_cast<unsigned long long>(*reinterpret_cast<const uint64_t*>(address));
			if (type_name == "ByteProperty")
				return static_cast<unsigned int>(*reinterpret_cast<const uint8_t*>(address));
			if (type_name == "StrProperty")
			{
				const FString* string = reinterpret_cast<const FString*>(address);
				return redact_sensitive_text(string->ToStringUTF8());
			}
			if (type_name == "NameProperty")
			{
				const FName* name = reinterpret_cast<const FName*>(address);
				return redact_sensitive_text(fname_to_std(*name));
			}
		}
		catch (...)
		{
		}
		return nullptr;
	}

	nlohmann::json export_property_json(FProperty* property, UObjectBase* object)
	{
		if (object == nullptr)
			return nullptr;
		const std::string type_name = property_type_name(property);
		if (!is_simple_property_type(type_name))
			return nullptr;
		const int array_dim = property->ArrayDimField();
		const int element_size = property->ElementSizeField();
		const char* base = reinterpret_cast<const char*>(object) + property->Offset_InternalField();
		if (array_dim > 1)
		{
			nlohmann::json array = nlohmann::json::array();
			for (int index = 0; index < array_dim; ++index)
			{
				const nlohmann::json value =
					read_scalar_at(property, base + static_cast<size_t>(index) * element_size, type_name);
				array.push_back(value);
			}
			return array;
		}
		const nlohmann::json value = read_scalar_at(property, base, type_name);
		if (!value.is_null())
			return value;
		std::string raw;
		if (!extract_text(property, object, raw))
			return nullptr;
		return parse_exported_value(type_name, raw);
	}

	nlohmann::json read_property_json_with_text(FProperty* property, UObjectBase* object)
	{
		const nlohmann::json scalar = export_property_json(property, object);
		if (!scalar.is_null())
			return scalar;
		std::string raw;
		if (extract_text(property, object, raw))
			return raw.empty() && property_type_name(property) == "ArrayProperty" ? std::string("()") : raw;
		if (property_type_name(property) == "ArrayProperty")
			return std::string("()");
		return nullptr;
	}

	FProperty* find_property(UStruct* cls, const std::string& option_name)
	{
		if (cls == nullptr)
			return nullptr;
		const std::string wanted = normalized_option_name(option_name);
		for (FProperty* property = cls->PropertyLinkField(); property != nullptr;
			property = property->PropertyLinkNextField())
		{
			const std::string name = fname_to_std(property->NamePrivateField());
			if (normalized_option_name(name) == wanted ||
				normalized_property_name(name) == wanted)
			{
				return property;
			}
		}
		return nullptr;
	}

	bool is_sensitive_field_name(const std::string& name)
	{
		const std::string lower = to_lower_ascii(name);
		static const char* markers[] = {
			"password", "secret", "token", "accesskey", "privatekey",
			"apikey", "webhook", "credential",
		};
		for (const char* marker : markers)
		{
			if (lower.find(marker) != std::string::npos)
				return true;
		}
		return false;
	}

	struct NativeOffsetCache
	{
		bool loaded = false;
		std::unordered_map<std::string, int64_t> offsets;
	};

	const NativeOffsetCache& native_offset_cache()
	{
		static NativeOffsetCache cache;
		static std::once_flag init_flag;
		std::call_once(init_flag, []()
		{
			std::lock_guard<std::mutex> lock(g_native_cache_mutex);
			try
			{
				const auto root = std::filesystem::u8path(AsaApi::Tools::GetCurrentDir()) /
					"ArkApi" / "Cache";
				std::error_code error;
				if (!std::filesystem::is_directory(root, error))
					return;

				std::filesystem::path newest;
				std::filesystem::file_time_type newest_time{};
				for (auto it = std::filesystem::recursive_directory_iterator(
					root, std::filesystem::directory_options::skip_permission_denied, error);
					!error && it != std::filesystem::recursive_directory_iterator(); it.increment(error))
				{
					if (!it->is_regular_file(error) || it->path().filename() != "cached_offsets.cache")
						continue;
					const auto write_time = it->last_write_time(error);
					if (error)
						continue;
					if (newest.empty() || write_time > newest_time)
					{
						newest = it->path();
						newest_time = write_time;
					}
				}
				if (newest.empty())
					return;

				std::ifstream input(newest, std::ios::binary);
				if (!input)
					return;
				while (true)
				{
					uint64_t key_size = 0;
					if (!input.read(reinterpret_cast<char*>(&key_size), sizeof(key_size)))
						break;
					if (key_size == 0 || key_size > 1024 * 1024)
						break;
					std::string key(static_cast<size_t>(key_size), '\0');
					if (!input.read(key.data(), static_cast<std::streamsize>(key_size)))
						break;
					int64_t offset = 0;
					if (!input.read(reinterpret_cast<char*>(&offset), sizeof(offset)))
						break;
					cache.offsets.emplace(std::move(key), offset);
				}
				cache.loaded = !cache.offsets.empty();
			}
			catch (...)
			{
				cache.loaded = false;
			}
		});
		return cache;
	}

	nlohmann::json read_native_scalar(const char* address, const std::string& type_name)
	{
		if (type_name == "BoolProperty")
			return *reinterpret_cast<const uint8_t*>(address) != 0;
		if (type_name == "FloatProperty")
			return *reinterpret_cast<const float*>(address);
		if (type_name == "DoubleProperty")
			return *reinterpret_cast<const double*>(address);
		if (type_name == "IntProperty")
			return *reinterpret_cast<const int32_t*>(address);
		if (type_name == "Int64Property")
			return static_cast<long long>(*reinterpret_cast<const int64_t*>(address));
		if (type_name == "UInt32Property")
			return static_cast<unsigned long long>(*reinterpret_cast<const uint32_t*>(address));
		if (type_name == "ByteProperty")
			return static_cast<unsigned int>(*reinterpret_cast<const uint8_t*>(address));
		return nullptr;
	}

	nlohmann::json read_native_property(const NativeFieldDescriptor& descriptor, const char* address)
	{
		const std::string type_name = descriptor.property_type;
		const int array_dim = descriptor.array_dim;
		if (array_dim <= 1)
			return read_native_scalar(address, type_name);
		size_t element_size = 0;
		if (type_name == "BoolProperty" || type_name == "ByteProperty")
			element_size = 1;
		else if (type_name == "FloatProperty" || type_name == "IntProperty" || type_name == "UInt32Property")
			element_size = 4;
		else if (type_name == "DoubleProperty" || type_name == "Int64Property")
			element_size = 8;
		else
			return nullptr;
		nlohmann::json array = nlohmann::json::array();
		for (int index = 0; index < array_dim; ++index)
			array.push_back(read_native_scalar(address + static_cast<size_t>(index) * element_size, type_name));
		return array;
	}

	const char* native_label_of(UObjectBase* object)
	{
		if (object == nullptr)
			return nullptr;
		if (object == game_mode_object())
			return "game_mode";
		if (object == game_state_object())
			return "game_state";
		if (object == user_settings_object())
			return "game_user_settings";
		return nullptr;
	}

	bool find_native_descriptor(
		const char* object_label,
		const std::string& field_name,
		const NativeFieldDescriptor*& descriptor,
		int64_t& offset)
	{
		if (object_label == nullptr)
			return false;
		const NativeOffsetCache& cache = native_offset_cache();
		if (!cache.loaded)
			return false;
		const std::string wanted = normalized_option_name(field_name);
		const std::string wanted_property = normalized_property_name(field_name);
		for (const NativeFieldDescriptor& candidate : kNativeFields)
		{
			if (std::strcmp(candidate.object_label, object_label) != 0)
				continue;
			const std::string name = candidate.field_name;
			if (name.empty() || is_sensitive_field_name(name))
				continue;
			if (normalized_option_name(name) != wanted &&
				normalized_property_name(name) != wanted_property)
				continue;
			const auto found = cache.offsets.find(candidate.cache_key);
			if (found == cache.offsets.end() || found->second < 0 || found->second > 1024 * 1024)
				continue;
			descriptor = &candidate;
			offset = found->second;
			return true;
		}
		return false;
	}

	bool find_native_value(UObjectBase* object, const char* object_label, const std::string& option, nlohmann::json& out)
	{
		if (object == nullptr || object_label == nullptr)
			return false;
		const NativeOffsetCache& cache = native_offset_cache();
		if (!cache.loaded)
			return false;
		const std::string wanted = normalized_option_name(option);
		const std::string wanted_property = normalized_property_name(option);
		for (const NativeFieldDescriptor& descriptor : kNativeFields)
		{
			if (std::strcmp(descriptor.object_label, object_label) != 0)
				continue;
			const std::string name = descriptor.field_name;
			if (name.empty() || is_sensitive_field_name(name))
				continue;
			if (normalized_option_name(name) != wanted &&
				normalized_property_name(name) != wanted_property)
				continue;
			const auto found = cache.offsets.find(descriptor.cache_key);
			if (found == cache.offsets.end() || found->second < 0 || found->second > 1024 * 1024)
				continue;
			const char* address = reinterpret_cast<const char*>(object) + found->second;
			const nlohmann::json value = read_native_property(descriptor, address);
			if (!value.is_null())
			{
				out = value;
				return true;
			}
		}
		return false;
	}

	nlohmann::json reflect_object(UObjectBase* object, bool include_metadata, const char* object_label = nullptr)
	{
		nlohmann::json result;
		if (object == nullptr)
		{
			result["available"] = false;
			return result;
		}
		auto* cls = object->ClassPrivateField();
		const std::string class_name = class_name_of(object);
		result["available"] = true;
		result["class"] = class_name;
		result["object"] = reinterpret_cast<uintptr_t>(object);

		nlohmann::json values = nlohmann::json::object();
		if (cls != nullptr)
		{
			for (FProperty* property = cls->PropertyLinkField(); property != nullptr;
				property = property->PropertyLinkNextField())
			{
				const std::string name = fname_to_std(property->NamePrivateField());
				if (name.empty())
					continue;
				const std::string type_name = property_type_name(property);
				nlohmann::json value = export_property_json(property, object);
				if (!value.is_null() && is_sensitive_field_name(name))
					value = "***";
				if (!value.is_null() && !values.contains(name))
					values[name] = value;

				if (include_metadata)
				{
					nlohmann::json prop;
					prop["name"] = name;
					prop["type"] = type_name;
					prop["offset"] = property->Offset_InternalField();
					prop["array_dim"] = property->ArrayDimField();
					prop["source"] = "uproperty";
					if (!value.is_null())
						prop["value"] = value;
					result["properties"].push_back(std::move(prop));
				}
			}
		}

		if (object_label != nullptr)
		{
			const NativeOffsetCache& cache = native_offset_cache();
			result["native_cache_loaded"] = cache.loaded;
			if (cache.loaded)
			{
				for (const NativeFieldDescriptor& descriptor : kNativeFields)
				{
					if (std::strcmp(descriptor.object_label, object_label) != 0)
						continue;
					const std::string name = descriptor.field_name;
					if (name.empty() || values.contains(name) || is_sensitive_field_name(name))
						continue;
					const auto found = cache.offsets.find(descriptor.cache_key);
					if (found == cache.offsets.end() || found->second < 0 || found->second > 1024 * 1024)
						continue;
					const char* address = reinterpret_cast<const char*>(object) + found->second;
					const nlohmann::json value = read_native_property(descriptor, address);
					if (value.is_null())
						continue;
					values[name] = value;
					if (include_metadata)
					{
						nlohmann::json prop;
						prop["name"] = name;
						prop["type"] = descriptor.property_type;
						prop["offset"] = found->second;
						prop["array_dim"] = descriptor.array_dim;
						prop["source"] = "native";
						prop["value"] = value;
						result["properties"].push_back(std::move(prop));
					}
				}
			}
		}
		if (!include_metadata)
			result = std::move(values);
		else
			result["values"] = std::move(values);
		return result;
	}

	nlohmann::json reflect_objects(bool include_metadata)
	{
		nlohmann::json objects = nlohmann::json::object();
		objects["game_mode"] = reflect_object(game_mode_object(), include_metadata, "game_mode");
		objects["game_state"] = reflect_object(game_state_object(), include_metadata, "game_state");
		objects["game_user_settings"] = reflect_object(user_settings_object(), include_metadata, "game_user_settings");
		return objects;
	}

	nlohmann::json resolve_option_values(const std::vector<std::string>& options)
	{
		nlohmann::json result = nlohmann::json::object();
		if (options.empty())
			return result;
		std::array<UObjectBase*, 3> targets = {
			game_mode_object(),
			game_state_object(),
			user_settings_object(),
		};
		std::array<const char*, 3> labels = {
			"game_mode",
			"game_state",
			"game_user_settings",
		};
		for (const std::string& option : options)
		{
			bool found = false;
			for (size_t index = 0; index < targets.size(); ++index)
			{
				UObjectBase* target = targets[index];
				if (target == nullptr)
					continue;
				FProperty* property = find_property(target->ClassPrivateField(), option);
				if (property != nullptr)
				{
					const nlohmann::json value = read_property_json_with_text(property, target);
					if (!value.is_null())
					{
						result[option] = value;
						found = true;
						break;
					}
				}
				nlohmann::json native_value;
				if (find_native_value(target, labels[index], option, native_value))
				{
					result[option] = native_value;
					found = true;
					break;
				}
			}
			if (!found)
				result[option] = nullptr;
		}
		return result;
	}

	struct ResolvedField
	{
		FProperty* property = nullptr;
		const NativeFieldDescriptor* native = nullptr;
		int offset = 0;
		std::string source;
		std::string type_name;
		int array_dim = 1;
	};

	bool resolve_field_handle(UObjectBase* object, const std::string& field_name, ResolvedField& out)
	{
		if (object == nullptr)
			return false;
		if (is_sensitive_field_name(field_name))
			throw std::runtime_error("refusing to access sensitive field: " + field_name);
		FProperty* property = find_property(object->ClassPrivateField(), field_name);
		if (property != nullptr)
		{
			out.property = property;
			out.offset = property->Offset_InternalField();
			out.source = "uproperty";
			out.type_name = property_type_name(property);
			out.array_dim = property->ArrayDimField();
			return true;
		}
		int64_t native_offset = 0;
		const NativeFieldDescriptor* descriptor = nullptr;
		if (find_native_descriptor(native_label_of(object), field_name, descriptor, native_offset))
		{
			out.native = descriptor;
			out.offset = static_cast<int>(native_offset);
			out.source = "native";
			out.type_name = descriptor->property_type;
			out.array_dim = descriptor->array_dim;
			return true;
		}
		return false;
	}

	nlohmann::json read_field_value(UObjectBase* object, const ResolvedField& handle)
	{
		if (handle.property != nullptr)
			return read_property_json_with_text(handle.property, object);
		if (handle.native != nullptr)
		{
			const char* address = reinterpret_cast<const char*>(object) + handle.offset;
			return read_native_property(*handle.native, address);
		}
		return nullptr;
	}

	void write_native_scalar(const ResolvedField& handle, void* address, const std::string& raw)
	{
		const std::string type = handle.type_name;
		const std::string lower = to_lower_ascii(raw);
		if (type == "BoolProperty")
		{
			const bool value = lower == "true" || lower == "1" || lower == "yes";
			*reinterpret_cast<uint8_t*>(address) = value ? 1 : 0;
			return;
		}
		char* end = nullptr;
		if (type == "FloatProperty")
		{
			const float value = std::strtof(raw.c_str(), &end);
			if (end == raw.c_str()) throw std::runtime_error("invalid float value: " + raw);
			*reinterpret_cast<float*>(address) = value;
			return;
		}
		if (type == "DoubleProperty")
		{
			const double value = std::strtod(raw.c_str(), &end);
			if (end == raw.c_str()) throw std::runtime_error("invalid double value: " + raw);
			*reinterpret_cast<double*>(address) = value;
			return;
		}
		if (type == "IntProperty")
		{
			const long long value = std::strtoll(raw.c_str(), &end, 10);
			if (end == raw.c_str()) throw std::runtime_error("invalid int value: " + raw);
			*reinterpret_cast<int32_t*>(address) = static_cast<int32_t>(value);
			return;
		}
		if (type == "Int64Property")
		{
			const long long value = std::strtoll(raw.c_str(), &end, 10);
			if (end == raw.c_str()) throw std::runtime_error("invalid int64 value: " + raw);
			*reinterpret_cast<int64_t*>(address) = static_cast<int64_t>(value);
			return;
		}
		if (type == "UInt32Property")
		{
			const unsigned long long value = std::strtoull(raw.c_str(), &end, 10);
			if (end == raw.c_str()) throw std::runtime_error("invalid uint32 value: " + raw);
			*reinterpret_cast<uint32_t*>(address) = static_cast<uint32_t>(value);
			return;
		}
		if (type == "ByteProperty")
		{
			const unsigned long long value = std::strtoull(raw.c_str(), &end, 10);
			if (end == raw.c_str()) throw std::runtime_error("invalid byte value: " + raw);
			*reinterpret_cast<uint8_t*>(address) = static_cast<uint8_t>(value);
			return;
		}
		throw std::runtime_error("unsupported native field type: " + type);
	}

	nlohmann::json set_field_value(UObjectBase* object, const std::string& field_name, const std::string& raw)
	{
		ResolvedField handle;
		if (!resolve_field_handle(object, field_name, handle))
			throw std::runtime_error("field not found: " + field_name);
		if (handle.array_dim > 1)
			throw std::runtime_error("array field writes are not supported: " + field_name);
		const nlohmann::json old_value = read_field_value(object, handle);
		if (handle.property != nullptr)
		{
			char* address = reinterpret_cast<char*>(object) + handle.offset;
			FString wide = FString::FromStringUTF8(raw);
			const wchar_t* import_result = handle.property->ImportText_Direct(
				*wide,
				address,
				reinterpret_cast<UObject*>(object),
				0,
				nullptr);
			if (import_result == nullptr)
				throw std::runtime_error("ImportText_Direct failed for field: " + field_name);
		}
		else
		{
			char* address = reinterpret_cast<char*>(object) + handle.offset;
			write_native_scalar(handle, address, raw);
		}
		return {
			{"field", field_name},
			{"source", handle.source},
			{"type", handle.type_name},
			{"old", old_value},
			{"new", read_field_value(object, handle)},
		};
	}

	nlohmann::json resolve_capture_fields(UObjectBase* object, const std::vector<std::string>& fields)
	{
		nlohmann::json result = nlohmann::json::object();
		auto* cls = object != nullptr ? object->ClassPrivateField() : nullptr;
		const char* native_label = native_label_of(object);
		for (const std::string& field : fields)
		{
			FProperty* property = find_property(cls, field);
			if (property != nullptr)
			{
				const nlohmann::json value = read_property_json_with_text(property, object);
				if (!value.is_null())
				{
					result[field] = value;
					continue;
				}
			}
			nlohmann::json native_value;
			if (native_label != nullptr && find_native_value(object, native_label, field, native_value))
				result[field] = native_value;
			else
				result[field] = nullptr;
		}
		return result;
	}

	nlohmann::json base_event(const char* event_name)
	{
		nlohmann::json event;
		event["schema_version"] = kSchemaVersion;
		event["event"] = event_name;
		event["plugin"] = kPluginName;
		event["plugin_version"] = kPluginVersion;
		event["pid"] = static_cast<unsigned long>(GetCurrentProcessId());
		event["timestamp_ms"] = now_ms();
		event["server_status"] =
			AsaApi::GetApiUtils().GetStatus() == AsaApi::ServerStatus::Ready ? "ready" : "loading";
		return event;
	}

	std::string redact_command_line(std::string command_line)
	{
		return redact_sensitive_text(std::move(command_line));
	}

	std::string command_line_utf8()
	{
		const wchar_t* wide = GetCommandLineW();
		if (wide == nullptr)
			return {};
		const int required = WideCharToMultiByte(CP_UTF8, 0, wide, -1, nullptr, 0, nullptr, nullptr);
		if (required <= 0)
			return {};
		std::string result(static_cast<size_t>(required - 1), '\0');
		WideCharToMultiByte(CP_UTF8, 0, wide, -1, result.data(), required, nullptr, nullptr);
		return redact_command_line(std::move(result));
	}

	nlohmann::json build_snapshot(const char* event_name)
	{
		nlohmann::json snapshot = base_event(event_name);
		snapshot["api_version"] = AsaApi::Tools::GetApiVersion();
		snapshot["command_line"] = command_line_utf8();

		try
		{
			auto* game_mode = game_mode_object();
			if (game_mode != nullptr)
				snapshot["game_mode"] = reflect_object(game_mode, false, "game_mode");
			auto* game_state = game_state_object();
			if (game_state != nullptr)
				snapshot["game_state"] = reflect_object(game_state, false, "game_state");
			auto* user_settings = user_settings_object();
			if (user_settings != nullptr)
				snapshot["game_user_settings"] = reflect_object(user_settings, false, "game_user_settings");
		}
		catch (const std::exception& error)
		{
			snapshot["error"] = error.what();
		}
		catch (...)
		{
			snapshot["error"] = "unknown native exception while reading config";
		}
		return snapshot;
	}

	std::string manifest_label_for_class(const std::string& class_name)
	{
		for (const NativeFieldDescriptor& descriptor : kNativeFields)
		{
			if (class_name == descriptor.class_name)
				return descriptor.object_label;
		}
		return {};
	}

	void add_class_reflection(nlohmann::json& objects, const std::string& class_name)
	{
		UClass* resolved = AsaApi::ResolveClass(class_name.c_str());
		if (resolved == nullptr)
		{
			objects["class:" + class_name] = {
				{"available", false},
				{"error", "class not found"},
			};
			return;
		}
		TArray<UObject*> instances;
		Globals::GetObjectsOfClass(resolved, instances, false,
			EObjectFlags::RF_NoFlags, EInternalObjectFlags::None);
		if (instances.Num() == 0)
		{
			objects["class:" + class_name] = {
				{"available", false},
				{"error", "no instances"},
			};
			return;
		}
		const std::string manifest_label = manifest_label_for_class(class_name);
		const char* native_label = manifest_label.empty() ? nullptr : manifest_label.c_str();
		for (int index = 0; index < instances.Num(); ++index)
		{
			UObjectBase* object = static_cast<UObjectBase*>(instances[index]);
			if (object == nullptr)
				continue;
			const std::string label = "class:" + class_name + "[" + std::to_string(index) + "]";
			objects[label] = reflect_object(object, true, native_label);
		}
	}

	nlohmann::json build_reflection_dump(const std::vector<std::string>& extra_classes = {})
	{
		nlohmann::json dump = base_event("reflection_dump");
		dump["api_version"] = AsaApi::Tools::GetApiVersion();
		try
		{
			dump["objects"] = reflect_objects(true);
			for (const std::string& class_name : extra_classes)
				add_class_reflection(dump["objects"], class_name);
		}
		catch (const std::exception& error)
		{
			dump["error"] = error.what();
		}
		catch (...)
		{
			dump["error"] = "unknown native exception while reflecting classes";
		}
		return dump;
	}

	void log_ready_once()
	{
		static std::atomic<bool> logged{false};
		if (logged.exchange(true))
			return;
		write_event(build_snapshot("server_ready"));
	}

	DECLARE_HOOK(AShooterGameMode_BeginPlay, void, AShooterGameMode*);
	void Hook_AShooterGameMode_BeginPlay(AShooterGameMode* game_mode)
	{
		AShooterGameMode_BeginPlay_original(game_mode);
		if (g_enabled)
			log_ready_once();
	}

	// ---------------------------------------------------------------------
	// Generic data-driven hooks
	// ---------------------------------------------------------------------

	struct HookRecord
	{
		bool used = false;
		bool installed = false;
		std::string id;
		std::string symbol;
		std::string signature;
		std::vector<std::string> options;
		std::vector<std::string> capture_fields;
		int max_events = 8;
		std::atomic<int> event_count{0};
	};

	std::array<std::array<HookRecord, kMaxHookSlots>, SIG_COUNT> g_hook_slots;
	std::mutex g_hook_load_mutex;

	HookRecord* hook_record_for(int sig, int slot)
	{
		if (sig < 0 || sig >= SIG_COUNT || slot < 0 || slot >= kMaxHookSlots)
			return nullptr;
		HookRecord& record = g_hook_slots[sig][slot];
		return record.used && record.installed ? &record : nullptr;
	}

	nlohmann::json make_hook_event(
		HookRecord& record,
		const char* phase,
		UObjectBase* object,
		const nlohmann::json& args,
		const nlohmann::json& return_value = nlohmann::json(nullptr))
	{
		nlohmann::json event = base_event("hook");
		event["id"] = record.id;
		event["symbol"] = record.symbol;
		event["signature"] = record.signature;
		event["phase"] = phase;
		event["object"] = reinterpret_cast<uintptr_t>(object);
		event["args"] = args;
		if (!return_value.is_null())
			event["return"] = return_value;
		const bool ready = AsaApi::GetApiUtils().GetStatus() == AsaApi::ServerStatus::Ready;
		if (ready)
		{
			event["class"] = class_name_of(object);
			event["fields"] = resolve_capture_fields(object, record.capture_fields);
			event["options"] = resolve_option_values(record.options);
		}
		else
		{
			event["class"] = nullptr;
			event["fields"] = nlohmann::json::object();
			event["options"] = nlohmann::json::object();
		}
		return event;
	}

	void run_hook_before(HookRecord& record, UObjectBase* object, const nlohmann::json& args)
	{
		write_event(make_hook_event(record, "before", object, args));
	}

	void run_hook_after(
		HookRecord& record,
		UObjectBase* object,
		const nlohmann::json& args,
		const nlohmann::json& return_value = nlohmann::json(nullptr))
	{
		write_event(make_hook_event(record, "after", object, args, return_value));
	}

	bool should_log_hook(HookRecord& record)
	{
		if (AsaApi::GetApiUtils().GetStatus() != AsaApi::ServerStatus::Ready)
			return false;
		if (record.event_count.load() + 2 > record.max_events)
			return false;
		record.event_count.fetch_add(2);
		return true;
	}

	using FnObject = void(__fastcall*)(UObjectBase*);
	using FnObjectFloat = void(__fastcall*)(UObjectBase*, float);
	using FnObjectDouble = void(__fastcall*)(UObjectBase*, double);
	using FnObjectInt = void(__fastcall*)(UObjectBase*, int);
	using FnObjectBool = void(__fastcall*)(UObjectBase*, bool);

	template <int N>
	struct ObjectSlot
	{
		static inline FnObject original = nullptr;

		static void __fastcall detour(UObjectBase* object)
		{
			HookRecord* record = hook_record_for(SIG_OBJECT, N);
			const bool log = record != nullptr && should_log_hook(*record);
			const nlohmann::json args = nlohmann::json::object();
			if (log)
				run_hook_before(*record, object, args);
			if (original != nullptr)
				original(object);
			if (log)
				run_hook_after(*record, object, args);
		}
	};

	template <int N>
	struct ObjectFloatSlot
	{
		static inline FnObjectFloat original = nullptr;

		static void __fastcall detour(UObjectBase* object, float argument)
		{
			HookRecord* record = hook_record_for(SIG_OBJECT_FLOAT, N);
			const bool log = record != nullptr && should_log_hook(*record);
			const nlohmann::json args = {{"float", static_cast<double>(argument)}};
			if (log)
				run_hook_before(*record, object, args);
			if (original != nullptr)
				original(object, argument);
			if (log)
				run_hook_after(*record, object, args);
		}
	};

	template <int N>
	struct ObjectDoubleSlot
	{
		static inline FnObjectDouble original = nullptr;

		static void __fastcall detour(UObjectBase* object, double argument)
		{
			HookRecord* record = hook_record_for(SIG_OBJECT_DOUBLE, N);
			const bool log = record != nullptr && should_log_hook(*record);
			const nlohmann::json args = {{"double", argument}};
			if (log)
				run_hook_before(*record, object, args);
			if (original != nullptr)
				original(object, argument);
			if (log)
				run_hook_after(*record, object, args);
		}
	};

	template <int N>
	struct ObjectIntSlot
	{
		static inline FnObjectInt original = nullptr;

		static void __fastcall detour(UObjectBase* object, int argument)
		{
			HookRecord* record = hook_record_for(SIG_OBJECT_INT, N);
			const bool log = record != nullptr && should_log_hook(*record);
			const nlohmann::json args = {{"int", argument}};
			if (log)
				run_hook_before(*record, object, args);
			if (original != nullptr)
				original(object, argument);
			if (log)
				run_hook_after(*record, object, args);
		}
	};

	template <int N>
	struct ObjectBoolSlot
	{
		static inline FnObjectBool original = nullptr;

		static void __fastcall detour(UObjectBase* object, bool argument)
		{
			HookRecord* record = hook_record_for(SIG_OBJECT_BOOL, N);
			const bool log = record != nullptr && should_log_hook(*record);
			const nlohmann::json args = {{"bool", argument}};
			if (log)
				run_hook_before(*record, object, args);
			if (original != nullptr)
				original(object, argument);
			if (log)
				run_hook_after(*record, object, args);
		}
	};

	using FnObjectRetFloat = float(__fastcall*)(UObjectBase*);
	using FnObjectObjectRetFloat = float(__fastcall*)(UObjectBase*, UObjectBase*);
	using FnObjectIntRetFloat = float(__fastcall*)(UObjectBase*, int);
	using FnObjectObjectRetInt = int(__fastcall*)(UObjectBase*, UObjectBase*);
	using FnObjectClassRetFloat = float(__fastcall*)(UObjectBase*, UClass**);
	using FnObjectFnameRetFloat = float(__fastcall*)(UObjectBase*, FName);
	using FnObjectRetInt = int(__fastcall*)(UObjectBase*);
	using FnObjectFloatPointer = void(__fastcall*)(UObjectBase*, float*);

	template <int N>
	struct ObjectRetFloatSlot
	{
		static inline FnObjectRetFloat original = nullptr;

		static float __fastcall detour(UObjectBase* object)
		{
			HookRecord* record = hook_record_for(SIG_OBJECT_RET_FLOAT, N);
			const bool log = record != nullptr && should_log_hook(*record);
			const nlohmann::json args = nlohmann::json::object();
			if (log)
				run_hook_before(*record, object, args);
			float result = 0.0f;
			if (original != nullptr)
				result = original(object);
			if (log)
				run_hook_after(*record, object, args, static_cast<double>(result));
			return result;
		}
	};

	template <int N>
	struct ObjectIntRetFloatSlot
	{
		static inline FnObjectIntRetFloat original = nullptr;

		static float __fastcall detour(UObjectBase* object, int argument)
		{
			HookRecord* record = hook_record_for(SIG_OBJECT_INT_RET_FLOAT, N);
			const bool log = record != nullptr && should_log_hook(*record);
			const nlohmann::json args = {{"int", argument}};
			if (log)
				run_hook_before(*record, object, args);
			float result = 0.0f;
			if (original != nullptr)
				result = original(object, argument);
			if (log)
				run_hook_after(*record, object, args, static_cast<double>(result));
			return result;
		}
	};

	template <int N>
	struct ObjectFloatPointerSlot
	{
		static inline FnObjectFloatPointer original = nullptr;

		static void __fastcall detour(UObjectBase* object, float* amount)
		{
			HookRecord* record = hook_record_for(SIG_OBJECT_FLOAT_POINTER, N);
			const bool log = record != nullptr && should_log_hook(*record);
			const float before = amount != nullptr ? *amount : 0.0f;
			const nlohmann::json args = {{"amount_before", before}};
			if (log)
				run_hook_before(*record, object, args);
			if (original != nullptr)
				original(object, amount);
			if (log)
				run_hook_after(*record, object, args, static_cast<double>(amount != nullptr ? *amount : 0.0f));
		}
	};

	template <int N>
	struct ObjectRetIntSlot
	{
		static inline FnObjectRetInt original = nullptr;

		static int __fastcall detour(UObjectBase* object)
		{
			HookRecord* record = hook_record_for(SIG_OBJECT_RET_INT, N);
			const bool log = record != nullptr && should_log_hook(*record);
			const nlohmann::json args = nlohmann::json::object();
			if (log)
				run_hook_before(*record, object, args);
			int result = 0;
			if (original != nullptr)
				result = original(object);
			if (log)
				run_hook_after(*record, object, args, result);
			return result;
		}
	};

	template <int N>
	struct ObjectObjectRetIntSlot
	{
		static inline FnObjectObjectRetInt original = nullptr;

		static int __fastcall detour(UObjectBase* object, UObjectBase* other)
		{
			HookRecord* record = hook_record_for(SIG_OBJECT_OBJECT_RET_INT, N);
			const bool log = record != nullptr && should_log_hook(*record);
			const nlohmann::json args = {
				{"object_ptr", reinterpret_cast<uintptr_t>(other)},
				{"object_class", class_name_of(other)},
			};
			if (log)
				run_hook_before(*record, object, args);
			int result = 0;
			if (original != nullptr)
				result = original(object, other);
			if (log)
				run_hook_after(*record, object, args, result);
			return result;
		}
	};

	template <int N>
	struct ObjectClassRetFloatSlot
	{
		static inline FnObjectClassRetFloat original = nullptr;

		static float __fastcall detour(UObjectBase* object, UClass** argument)
		{
			HookRecord* record = hook_record_for(SIG_OBJECT_CLASS_RET_FLOAT, N);
			UClass* cls = argument != nullptr ? *argument : nullptr;
			const bool log = record != nullptr && should_log_hook(*record);
			const nlohmann::json args = {
				{"arg_class_ptr", reinterpret_cast<uintptr_t>(cls)},
				{"arg_class", uclass_name(cls)},
			};
			if (log)
				run_hook_before(*record, object, args);
			float result = 0.0f;
			if (original != nullptr)
				result = original(object, argument);
			if (log)
				run_hook_after(*record, object, args, static_cast<double>(result));
			return result;
		}
	};

	template <int N>
	struct ObjectFnameRetFloatSlot
	{
		static inline FnObjectFnameRetFloat original = nullptr;

		static float __fastcall detour(UObjectBase* object, FName argument)
		{
			HookRecord* record = hook_record_for(SIG_OBJECT_FNAME_RET_FLOAT, N);
			const bool log = record != nullptr && should_log_hook(*record);
			const nlohmann::json args = {{"fname", fname_to_std(argument)}};
			if (log)
				run_hook_before(*record, object, args);
			float result = 0.0f;
			if (original != nullptr)
				result = original(object, argument);
			if (log)
				run_hook_after(*record, object, args, static_cast<double>(result));
			return result;
		}
	};

	template <int N>
	struct ObjectObjectRetFloatSlot
	{
		static inline FnObjectObjectRetFloat original = nullptr;

		static float __fastcall detour(UObjectBase* object, UObjectBase* other)
		{
			HookRecord* record = hook_record_for(SIG_OBJECT_OBJECT_RET_FLOAT, N);
			const bool log = record != nullptr && should_log_hook(*record);
			const nlohmann::json args = {
				{"object_ptr", reinterpret_cast<uintptr_t>(other)},
				{"object_class", class_name_of(other)},
			};
			if (log)
				run_hook_before(*record, object, args);
			float result = 0.0f;
			if (original != nullptr)
				result = original(object, other);
			if (log)
				run_hook_after(*record, object, args, static_cast<double>(result));
			return result;
		}
	};

	template <template <int> class Slot, int N = 0>
	LPVOID install_slot(int wanted_slot, const std::string& symbol, bool& installed)
	{
		LPVOID detour = nullptr;
		if constexpr (N < kMaxHookSlots)
		{
			if (N == wanted_slot)
			{
				installed = AsaApi::GetHooks().SetHook(
					symbol,
					reinterpret_cast<LPVOID>(&Slot<N>::detour),
					&Slot<N>::original);
				if (installed)
					detour = reinterpret_cast<LPVOID>(&Slot<N>::detour);
				return detour;
			}
			if constexpr (N + 1 < kMaxHookSlots)
				return install_slot<Slot, N + 1>(wanted_slot, symbol, installed);
		}
		return nullptr;
	}

	template <template <int> class Slot, int N = 0>
	void disable_slot(int wanted_slot, const std::string& symbol, LPVOID detour)
	{
		if constexpr (N < kMaxHookSlots)
		{
			if (N == wanted_slot && detour != nullptr)
			{
				AsaApi::GetHooks().DisableHook(symbol, detour);
				return;
			}
			if constexpr (N + 1 < kMaxHookSlots)
				disable_slot<Slot, N + 1>(wanted_slot, symbol, detour);
		}
	}

	int signature_index(const std::string& name)
	{
		if (name == "object")
			return SIG_OBJECT;
		if (name == "object_float")
			return SIG_OBJECT_FLOAT;
		if (name == "object_double")
			return SIG_OBJECT_DOUBLE;
		if (name == "object_int")
			return SIG_OBJECT_INT;
		if (name == "object_bool")
			return SIG_OBJECT_BOOL;
		if (name == "object_return_float")
			return SIG_OBJECT_RET_FLOAT;
		if (name == "object_object_return_float")
			return SIG_OBJECT_OBJECT_RET_FLOAT;
		if (name == "object_class_return_float")
			return SIG_OBJECT_CLASS_RET_FLOAT;
		if (name == "object_fname_return_float")
			return SIG_OBJECT_FNAME_RET_FLOAT;
		if (name == "object_return_int")
			return SIG_OBJECT_RET_INT;
		if (name == "object_int_return_float")
			return SIG_OBJECT_INT_RET_FLOAT;
		if (name == "object_object_return_int")
			return SIG_OBJECT_OBJECT_RET_INT;
		if (name == "object_float_pointer")
			return SIG_OBJECT_FLOAT_POINTER;
		return -1;
	}

	LPVOID install_slot_for_signature(int sig, int slot, const std::string& symbol, bool& installed)
	{
		switch (sig)
		{
		case SIG_OBJECT:
			return install_slot<ObjectSlot>(slot, symbol, installed);
		case SIG_OBJECT_FLOAT:
			return install_slot<ObjectFloatSlot>(slot, symbol, installed);
		case SIG_OBJECT_DOUBLE:
			return install_slot<ObjectDoubleSlot>(slot, symbol, installed);
		case SIG_OBJECT_INT:
			return install_slot<ObjectIntSlot>(slot, symbol, installed);
		case SIG_OBJECT_BOOL:
			return install_slot<ObjectBoolSlot>(slot, symbol, installed);
		case SIG_OBJECT_RET_FLOAT:
			return install_slot<ObjectRetFloatSlot>(slot, symbol, installed);
		case SIG_OBJECT_OBJECT_RET_FLOAT:
			return install_slot<ObjectObjectRetFloatSlot>(slot, symbol, installed);
		case SIG_OBJECT_CLASS_RET_FLOAT:
			return install_slot<ObjectClassRetFloatSlot>(slot, symbol, installed);
		case SIG_OBJECT_FNAME_RET_FLOAT:
			return install_slot<ObjectFnameRetFloatSlot>(slot, symbol, installed);
		case SIG_OBJECT_RET_INT:
			return install_slot<ObjectRetIntSlot>(slot, symbol, installed);
		case SIG_OBJECT_INT_RET_FLOAT:
			return install_slot<ObjectIntRetFloatSlot>(slot, symbol, installed);
		case SIG_OBJECT_OBJECT_RET_INT:
			return install_slot<ObjectObjectRetIntSlot>(slot, symbol, installed);
		case SIG_OBJECT_FLOAT_POINTER:
			return install_slot<ObjectFloatPointerSlot>(slot, symbol, installed);
		default:
			return nullptr;
		}
	}

	void disable_slot_for_signature(int sig, int slot, const std::string& symbol, LPVOID detour)
	{
		switch (sig)
		{
		case SIG_OBJECT:
			disable_slot<ObjectSlot>(slot, symbol, detour);
			break;
		case SIG_OBJECT_FLOAT:
			disable_slot<ObjectFloatSlot>(slot, symbol, detour);
			break;
		case SIG_OBJECT_DOUBLE:
			disable_slot<ObjectDoubleSlot>(slot, symbol, detour);
			break;
		case SIG_OBJECT_INT:
			disable_slot<ObjectIntSlot>(slot, symbol, detour);
			break;
		case SIG_OBJECT_BOOL:
			disable_slot<ObjectBoolSlot>(slot, symbol, detour);
			break;
		case SIG_OBJECT_RET_FLOAT:
			disable_slot<ObjectRetFloatSlot>(slot, symbol, detour);
			break;
		case SIG_OBJECT_OBJECT_RET_FLOAT:
			disable_slot<ObjectObjectRetFloatSlot>(slot, symbol, detour);
			break;
		case SIG_OBJECT_CLASS_RET_FLOAT:
			disable_slot<ObjectClassRetFloatSlot>(slot, symbol, detour);
			break;
		case SIG_OBJECT_FNAME_RET_FLOAT:
			disable_slot<ObjectFnameRetFloatSlot>(slot, symbol, detour);
			break;
		case SIG_OBJECT_RET_INT:
			disable_slot<ObjectRetIntSlot>(slot, symbol, detour);
			break;
		case SIG_OBJECT_INT_RET_FLOAT:
			disable_slot<ObjectIntRetFloatSlot>(slot, symbol, detour);
			break;
		case SIG_OBJECT_OBJECT_RET_INT:
			disable_slot<ObjectObjectRetIntSlot>(slot, symbol, detour);
			break;
		case SIG_OBJECT_FLOAT_POINTER:
			disable_slot<ObjectFloatPointerSlot>(slot, symbol, detour);
			break;
		default:
			break;
		}
	}

	void load_hooks(nlohmann::json& hook_summary)
	{
		hook_summary = nlohmann::json::array();
		const std::string hooks_path = get_env("AASM_VERIFY_PROBE_HOOKS");
		if (hooks_path.empty())
			return;

		std::ifstream input(hooks_path);
		if (!input)
			throw std::runtime_error("hook config not found: " + hooks_path);
		nlohmann::json descriptors;
		input >> descriptors;
		if (!descriptors.is_array())
			throw std::runtime_error("hook config must be a JSON array: " + hooks_path);

		std::lock_guard<std::mutex> lock(g_hook_load_mutex);
		for (const auto& descriptor : descriptors)
		{
			nlohmann::json summary;
			try
			{
				const std::string id = descriptor.value("id", std::string{});
				const std::string symbol = descriptor.value("symbol", std::string{});
				const std::string signature = descriptor.value("signature", std::string{});
				if (id.empty() || symbol.empty())
					throw std::runtime_error("hook descriptor requires id and symbol");
				const int sig = signature_index(signature);
				if (sig < 0)
					throw std::runtime_error("unsupported hook signature: " + signature);

				int slot = -1;
				for (int index = 0; index < kMaxHookSlots; ++index)
				{
					if (!g_hook_slots[sig][index].used)
					{
						slot = index;
						break;
					}
				}
				if (slot < 0)
					throw std::runtime_error("no free hook slot for signature: " + signature);

				HookRecord& record = g_hook_slots[sig][slot];
				record.used = true;
				record.id = id;
				record.symbol = symbol;
				record.signature = signature;
				record.max_events = descriptor.value("max_events", 8);
				if (descriptor.contains("options") && descriptor["options"].is_array())
					record.options = descriptor["options"].get<std::vector<std::string>>();
				if (descriptor.contains("capture_fields") && descriptor["capture_fields"].is_array())
					record.capture_fields = descriptor["capture_fields"].get<std::vector<std::string>>();

				bool installed = false;
				install_slot_for_signature(sig, slot, symbol, installed);
				record.installed = installed;
				if (!installed)
				{
					record.used = false;
					throw std::runtime_error("SetHook returned false");
				}
				summary["id"] = id;
				summary["symbol"] = symbol;
				summary["signature"] = signature;
				summary["installed"] = true;
			}
			catch (const std::exception& error)
			{
				summary["error"] = error.what();
			}
			hook_summary.push_back(std::move(summary));
		}
	}

	void unload_hooks()
	{
		for (int sig = 0; sig < SIG_COUNT; ++sig)
		{
			for (int slot = 0; slot < kMaxHookSlots; ++slot)
			{
				HookRecord& record = g_hook_slots[sig][slot];
				if (record.used && record.installed)
				{
					// AsaApi also disables hooks from our module on unload; keep the
					// record flag for clarity and avoid double-api assumptions.
					record.installed = false;
				}
				record.used = false;
			}
		}
	}

	HookRecord* find_hook_by_id(const std::string& id)
	{
		for (int sig = 0; sig < SIG_COUNT; ++sig)
		{
			for (int slot = 0; slot < kMaxHookSlots; ++slot)
			{
				HookRecord& record = g_hook_slots[sig][slot];
				if (record.used && record.installed && record.id == id)
					return &record;
			}
		}
		return nullptr;
	}

	bool property_matches_filter(UObjectBase* object, const std::string& field_name, const std::string& expected)
	{
		FProperty* property = find_property(object->ClassPrivateField(), field_name);
		if (property == nullptr)
			return false;
		const nlohmann::json value = export_property_json(property, object);
		if (value.is_boolean())
		{
			const std::string lower = to_lower_ascii(expected);
			return (value.get<bool>() && (lower == "true" || lower == "1")) ||
				(!value.get<bool>() && (lower == "false" || lower == "0"));
		}
		return to_lower_ascii(value.is_string() ? value.get<std::string>() : value.dump()) ==
			to_lower_ascii(expected);
	}

	UObjectBase* resolve_object_spec(const std::string& spec)
	{
		if (spec == "game_mode")
			return game_mode_object();
		if (spec == "game_state")
			return game_state_object();
		if (spec == "game_user_settings")
			return user_settings_object();

		const std::string component_prefix = "component:";
		if (spec.rfind(component_prefix, 0) == 0)
		{
			const std::string rest = spec.substr(component_prefix.size());
			const size_t split = rest.rfind(':');
			if (split == std::string::npos)
				throw std::runtime_error("component spec must be component:<object>:<field>");
			UObjectBase* owner = resolve_object_spec(rest.substr(0, split));
			if (owner == nullptr)
				return nullptr;
			ResolvedField handle;
			if (!resolve_field_handle(owner, rest.substr(split + 1), handle))
				return nullptr;
			char* address = reinterpret_cast<char*>(owner) + handle.offset;
			return *reinterpret_cast<UObjectBase**>(address);
		}
		if (spec == "game_state")
			return game_state_object();
		if (spec == "game_user_settings")
			return user_settings_object();

		const std::string prefix = "actor:";
		if (spec.rfind(prefix, 0) == 0)
		{
			std::string rest = spec.substr(prefix.size());
			std::string class_name;
			std::string filter_field;
			std::string filter_value;
			const size_t query = rest.find('?');
			if (query == std::string::npos)
			{
				class_name = rest;
			}
			else
			{
				class_name = rest.substr(0, query);
				const std::string filter = rest.substr(query + 1);
				const size_t equals = filter.find('=');
				if (equals == std::string::npos)
					throw std::runtime_error("actor filter must be field=value");
				filter_field = filter.substr(0, equals);
				filter_value = filter.substr(equals + 1);
			}

			UClass* resolved = AsaApi::ResolveClass(class_name.c_str());
			auto* world = AsaApi::GetApiUtils().GetWorld();
			if (world == nullptr || resolved == nullptr)
				return nullptr;
			auto* level = world->PersistentLevelField().Get();
			if (level == nullptr)
				return nullptr;
			for (auto* actor : level->ActorsField())
			{
				if (actor == nullptr || !actor->IsA(resolved))
					continue;
				auto* object = static_cast<UObjectBase*>(actor);
				if (filter_field.empty() || property_matches_filter(object, filter_field, filter_value))
					return object;
			}
			return nullptr;
		}

		const std::string class_prefix = "class:";
		if (spec.rfind(class_prefix, 0) == 0)
		{
			std::string rest = spec.substr(class_prefix.size());
			std::string class_name;
			std::string filter_field;
			std::string filter_value;
			const size_t query = rest.find('?');
			if (query == std::string::npos)
			{
				class_name = rest;
			}
			else
			{
				class_name = rest.substr(0, query);
				const std::string filter = rest.substr(query + 1);
				const size_t equals = filter.find('=');
				if (equals == std::string::npos)
					throw std::runtime_error("class filter must be field=value");
				filter_field = filter.substr(0, equals);
				filter_value = filter.substr(equals + 1);
			}

			UClass* resolved = AsaApi::ResolveClass(class_name.c_str());
			if (resolved == nullptr)
				return nullptr;
			TArray<UObject*> objects;
			Globals::GetObjectsOfClass(resolved, objects, true,
				EObjectFlags::RF_ClassDefaultObject, EInternalObjectFlags::None);
			for (int index = 0; index < objects.Num(); ++index)
			{
				auto* object = static_cast<UObjectBase*>(objects[index]);
				if (object == nullptr)
					continue;
				if (filter_field.empty() || property_matches_filter(object, filter_field, filter_value))
					return object;
			}
			return nullptr;
		}
		throw std::runtime_error("unknown object spec: " + spec);
	}

	nlohmann::json invoke_hook(const std::string& id, const std::string& object_spec, const std::string& arg)
	{
		HookRecord* record = find_hook_by_id(id);
		if (record == nullptr)
			throw std::runtime_error("unknown or uninstalled hook id: " + id);
		UObjectBase* object = resolve_object_spec(object_spec);
		if (object == nullptr)
			throw std::runtime_error("object not found for spec: " + object_spec);
		LPVOID address = GetAddress(record->symbol);
		if (address == nullptr)
			throw std::runtime_error("hook symbol address not found: " + record->symbol);

		if (record->signature == "object")
		{
			reinterpret_cast<FnObject>(address)(object);
			return nullptr;
		}
		if (record->signature == "object_float")
		{
			char* end = nullptr;
			const float value = std::strtof(arg.c_str(), &end);
			if (arg.empty() || end == arg.c_str())
				throw std::runtime_error("invoke requires a float argument");
			reinterpret_cast<FnObjectFloat>(address)(object, value);
			return nullptr;
		}
		if (record->signature == "object_double")
		{
			char* end = nullptr;
			const double value = std::strtod(arg.c_str(), &end);
			if (arg.empty() || end == arg.c_str())
				throw std::runtime_error("invoke requires a double argument");
			reinterpret_cast<FnObjectDouble>(address)(object, value);
			return nullptr;
		}
		if (record->signature == "object_int")
		{
			char* end = nullptr;
			const long value = std::strtol(arg.c_str(), &end, 10);
			if (arg.empty() || end == arg.c_str())
				throw std::runtime_error("invoke requires an integer argument");
			reinterpret_cast<FnObjectInt>(address)(object, static_cast<int>(value));
			return nullptr;
		}
		if (record->signature == "object_bool")
		{
			const std::string lower = to_lower_ascii(arg);
			reinterpret_cast<FnObjectBool>(address)(object, lower == "true" || lower == "1");
			return nullptr;
		}
		if (record->signature == "object_return_float")
		{
			const float result = reinterpret_cast<FnObjectRetFloat>(address)(object);
			return static_cast<double>(result);
		}
		if (record->signature == "object_object_return_float")
		{
			UObjectBase* other = resolve_object_spec(arg);
			if (other == nullptr)
				throw std::runtime_error("second object not found for spec: " + arg);
			const float result = reinterpret_cast<FnObjectObjectRetFloat>(address)(object, other);
			return static_cast<double>(result);
		}
		if (record->signature == "object_int_return_float")
		{
			char* end = nullptr;
			const long value = std::strtol(arg.c_str(), &end, 10);
			if (arg.empty() || end == arg.c_str())
				throw std::runtime_error("invoke requires an integer argument");
			const float result = reinterpret_cast<FnObjectIntRetFloat>(address)(object, static_cast<int>(value));
			return static_cast<double>(result);
		}
		if (record->signature == "object_return_int")
		{
			return reinterpret_cast<FnObjectRetInt>(address)(object);
		}
		if (record->signature == "object_fname_return_float")
		{
			FName fname(arg.c_str());
			const float result = reinterpret_cast<FnObjectFnameRetFloat>(address)(object, fname);
			return static_cast<double>(result);
		}
		if (record->signature == "object_class_return_float")
		{
			UClass* cls = nullptr;
			if (arg.rfind("class:", 0) == 0)
			{
				UObjectBase* argument_object = resolve_object_spec(arg);
				if (argument_object != nullptr)
					cls = argument_object->ClassPrivateField();
			}
			else
			{
				cls = AsaApi::ResolveClass(arg.c_str());
			}
			if (cls == nullptr)
				throw std::runtime_error("class not found for hook arg: " + arg);
			UClass* cls_storage = cls;
			const float result = reinterpret_cast<FnObjectClassRetFloat>(address)(object, &cls_storage);
			return static_cast<double>(result);
		}
		if (record->signature == "object_object_return_int")
		{
			UObjectBase* other = resolve_object_spec(arg);
			if (other == nullptr)
				throw std::runtime_error("second object not found for spec: " + arg);
			const int result = reinterpret_cast<FnObjectObjectRetInt>(address)(object, other);
			return result;
		}
		if (record->signature == "object_float_pointer")
		{
			char* end = nullptr;
			float amount = arg.empty() ? 1.0f : std::strtof(arg.c_str(), &end);
			if (!arg.empty() && end == arg.c_str())
				throw std::runtime_error("invoke requires a float argument for object_float_pointer");
			reinterpret_cast<FnObjectFloatPointer>(address)(object, &amount);
			return static_cast<double>(amount);
		}
		throw std::runtime_error("unsupported hook signature: " + record->signature);
	}

	void send_rcon(RCONClientConnection* connection, int packet_id, const nlohmann::json& response)
	{
		FString reply = FString::FromStringUTF8(response.dump());
		connection->SendMessageW(packet_id, 0, &reply);
	}

	void send_file_event_response(
		RCONClientConnection* connection,
		RCONPacket* packet,
		nlohmann::json& response,
		nlohmann::json& event)
	{
		const std::string event_name = event["event"].get<std::string>();
		write_event(event);
		response["snapshot_event"] = event_name;
		response["snapshot_file"] = g_output_path.string();
		const std::string dumped = event.dump();
		if (dumped.size() <= 3000)
			response["snapshot"] = std::move(event);
		send_rcon(connection, packet->Id, response);
	}

	class ProbeCommand
	{
	public:
		static void rcon(RCONClientConnection* connection, RCONPacket* packet, UWorld* /*world*/)
		{
			nlohmann::json response;
			response["schema_version"] = kSchemaVersion;

			try
			{
				TArray<FString> tokens;
				packet->Body.ParseIntoArray(tokens, L" ", true);
				if (tokens.IsValidIndex(0))
					tokens.RemoveAt(0);

				if (tokens.IsValidIndex(0) && tokens[0].ToStringUTF8() != g_nonce)
				{
					response["ok"] = false;
					response["error"] = "invalid probe nonce";
					send_rcon(connection, packet->Id, response);
					return;
				}

				const std::string action =
					tokens.IsValidIndex(1) ? tokens[1].ToStringUTF8() : std::string();
				if (action == "ping")
				{
					response["ok"] = true;
					response["plugin"] = kPluginName;
					response["plugin_version"] = kPluginVersion;
					send_rcon(connection, packet->Id, response);
					return;
				}

				if (action == "dump")
				{
					response["ok"] = true;
					nlohmann::json snapshot = build_snapshot("probe_dump");
					send_file_event_response(connection, packet, response, snapshot);
					return;
				}

				if (action == "reflect")
				{
					response["ok"] = true;
					std::vector<std::string> extra_classes;
					for (int index = 2; index < tokens.Num(); ++index)
						extra_classes.push_back(tokens[index].ToStringUTF8());
					nlohmann::json reflection = build_reflection_dump(extra_classes);
					send_file_event_response(connection, packet, response, reflection);
					return;
				}

				if (action == "invoke")
				{
					if (!tokens.IsValidIndex(3))
						throw std::runtime_error("usage: aasm.probe <nonce> invoke <hook-id> <object-spec> [arg]");
					const std::string id = tokens[2].ToStringUTF8();
					const std::string spec = tokens[3].ToStringUTF8();
					const std::string arg = tokens.IsValidIndex(4) ? tokens[4].ToStringUTF8() : std::string{};
					const nlohmann::json return_value = invoke_hook(id, spec, arg);
					response["ok"] = true;
					response["invoked"] = true;
					response["id"] = id;
					if (!return_value.is_null())
						response["return"] = return_value;
					send_rcon(connection, packet->Id, response);
					return;
				}

				if (action == "class")
				{
					if (tokens.Num() < 3)
						throw std::runtime_error("usage: aasm.probe <nonce> class <object-spec>");
					const std::string spec = tokens[2].ToStringUTF8();
					UObjectBase* object = resolve_object_spec(spec);
					if (object == nullptr)
						throw std::runtime_error("object not found for spec: " + spec);
					response["ok"] = true;
					response["class"] = class_name_of(object);
					send_rcon(connection, packet->Id, response);
					return;
				}

				if (action == "get")
				{
					if (tokens.Num() < 4)
						throw std::runtime_error("usage: aasm.probe <nonce> get <object-spec> <field>");
					const std::string spec = tokens[2].ToStringUTF8();
					const std::string field = tokens[3].ToStringUTF8();
					UObjectBase* object = resolve_object_spec(spec);
					if (object == nullptr)
						throw std::runtime_error("object not found for spec: " + spec);
					ResolvedField handle;
					if (!resolve_field_handle(object, field, handle))
						throw std::runtime_error("field not found: " + field);
					response["ok"] = true;
					response["field"] = field;
					response["source"] = handle.source;
					response["type"] = handle.type_name;
					response["value"] = read_field_value(object, handle);
					send_rcon(connection, packet->Id, response);
					return;
				}

				if (action == "set")
				{
					if (tokens.Num() < 5)
						throw std::runtime_error("usage: aasm.probe <nonce> set <object-spec> <field> <value>");
					const std::string spec = tokens[2].ToStringUTF8();
					const std::string field = tokens[3].ToStringUTF8();
					const std::string raw_value = tokens[4].ToStringUTF8();
					UObjectBase* object = resolve_object_spec(spec);
					if (object == nullptr)
						throw std::runtime_error("object not found for spec: " + spec);
					const nlohmann::json result = set_field_value(object, field, raw_value);
					response["ok"] = true;
					response["field"] = field;
					response["source"] = result["source"];
					response["type"] = result["type"];
					response["old"] = result["old"];
					response["new"] = result["new"];
					write_event(
						nlohmann::json{
							{"schema_version", kSchemaVersion},
							{"event", "field_set"},
							{"plugin", kPluginName},
							{"plugin_version", kPluginVersion},
							{"pid", static_cast<unsigned long>(GetCurrentProcessId())},
							{"timestamp_ms", now_ms()},
							{"object_spec", spec},
							{"object", reinterpret_cast<uintptr_t>(object)},
							{"class", class_name_of(object)},
							{"field", field},
							{"source", result["source"]},
							{"type", result["type"]},
							{"old", result["old"]},
							{"new", result["new"]},
						}
					);
					send_rcon(connection, packet->Id, response);
					return;
				}

				response["ok"] = false;
				response["error"] = "usage: aasm.probe <nonce> ping|dump|reflect|invoke|class|get|set ...";
				send_rcon(connection, packet->Id, response);
				return;
			}
			catch (const std::exception& error)
			{
				response["ok"] = false;
				response["error"] = error.what();
			}
			catch (...)
			{
				response["ok"] = false;
				response["error"] = "unknown probe failure";
			}

			send_rcon(connection, packet->Id, response);
		}
	};
}

extern "C" __declspec(dllexport) void Plugin_Init()
{
	g_nonce = get_env("AASM_VERIFY_PROBE_NONCE");
	if (g_nonce.empty())
		return; // QA-only: stay completely inert in normal server runs.

	const std::string output_override = get_env("AASM_VERIFY_PROBE_OUT");
	if (!output_override.empty())
	{
		g_output_path = std::filesystem::u8path(output_override);
	}
	else
	{
		const std::string current_dir = AsaApi::Tools::GetCurrentDir();
		g_output_path = std::filesystem::u8path(current_dir) / "logs" / "aasm_probe.jsonl";
	}

	g_enabled = true;

	nlohmann::json init;
	init["schema_version"] = kSchemaVersion;
	init["event"] = "plugin_init";
	init["plugin"] = kPluginName;
	init["plugin_version"] = kPluginVersion;
	init["pid"] = static_cast<unsigned long>(GetCurrentProcessId());
	init["timestamp_ms"] = now_ms();
	init["api_version"] = AsaApi::Tools::GetApiVersion();
	init["command_line"] = command_line_utf8();
	init["output_path"] = g_output_path.string();

	AsaApi::GetHooks().SetHook(
		"AShooterGameMode.BeginPlay()",
		Hook_AShooterGameMode_BeginPlay,
		&AShooterGameMode_BeginPlay_original);

	try
	{
		load_hooks(init["hooks"]);
	}
	catch (const std::exception& error)
	{
		init["hooks_error"] = error.what();
	}

	write_event(init);
	AsaApi::GetCommands().AddRconCommand("aasm.probe", &ProbeCommand::rcon);

	if (AsaApi::GetApiUtils().GetStatus() == AsaApi::ServerStatus::Ready)
		log_ready_once();
}

extern "C" __declspec(dllexport) void Plugin_Unload()
{
	if (!g_enabled)
		return;
	AsaApi::GetCommands().RemoveRconCommand("aasm.probe");
	AsaApi::GetHooks().DisableHook("AShooterGameMode.BeginPlay()", Hook_AShooterGameMode_BeginPlay);
	unload_hooks();
}
