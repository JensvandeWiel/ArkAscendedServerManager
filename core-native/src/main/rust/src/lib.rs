use std::ffi::{CStr, CString, c_char};
use std::path::Path;

use crate::version::get_asa_version;

mod version;

/// Reads the UTF-16 `ArkVersion` marker from the given executable path.
///
/// Returns a newly allocated C string owned by the caller, or null on error.
/// Callers must free non-null pointers with [`core_native_free_string`].
///
/// # Safety
///
/// `exec_path`, if non-null, must point to a valid NUL-terminated C string
/// readable for the duration of this call.
#[unsafe(no_mangle)]
pub unsafe extern "C" fn core_native_get_asa_version(exec_path: *const c_char) -> *mut c_char {
    if exec_path.is_null() {
        return std::ptr::null_mut();
    }

    // SAFETY: The caller upholds that `exec_path` is non-null and points to a valid
    // NUL-terminated C string for the duration of this call.
    let exec_path_cstr = unsafe { CStr::from_ptr(exec_path) };
    let exec_path_lossy = exec_path_cstr.to_string_lossy();
    let path = Path::new(exec_path_lossy.as_ref());

    let Ok(found_version) = get_asa_version(path) else {
        return std::ptr::null_mut();
    };

    CString::new(found_version).map_or_else(|_| std::ptr::null_mut(), CString::into_raw)
}

/// Frees a C string previously returned by [`core_native_get_asa_version`].
///
/// # Safety
///
/// `raw`, if non-null, must be a pointer previously returned by
/// [`core_native_get_asa_version`] and must not be freed more than once.
#[unsafe(no_mangle)]
pub unsafe extern "C" fn core_native_free_string(raw: *mut c_char) {
    if raw.is_null() {
        return;
    }

    // SAFETY: The caller upholds that `raw` originated from `CString::into_raw` in
    // this library and has not already been freed.
    unsafe {
        drop(CString::from_raw(raw));
    }
}
