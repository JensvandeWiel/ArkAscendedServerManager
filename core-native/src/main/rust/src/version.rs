use std::fs::File;
use std::io::{BufReader, Read, Seek, SeekFrom};
use std::path::Path;

const CHUNK_SIZE: usize = 1024 * 1024;
// "ArkVersion\0" encoded as UTF-16LE.
const ARK_VERSION_MARKER: &[u8] = &[
    0x41, 0x00, 0x72, 0x00, 0x6B, 0x00, 0x56, 0x00, 0x65, 0x00, 0x72, 0x00, 0x73, 0x00, 0x69, 0x00,
    0x6F, 0x00, 0x6E, 0x00, 0x00, 0x00,
];

fn fill_buffer(file: &mut File, buffer: &mut [u8], start: usize) -> std::io::Result<usize> {
    let mut valid_len = start;
    while valid_len < buffer.len() {
        let read = file.read(&mut buffer[valid_len..])?;
        if read == 0 {
            break;
        }
        valid_len += read;
    }
    Ok(valid_len)
}

fn find_marker_in_slice(data: &[u8], marker: &[u8]) -> Option<usize> {
    let first = marker.first().copied()?;
    let mut pos = 0;
    while let Some(rel_idx) = data[pos..].iter().position(|&b| b == first) {
        pos += rel_idx;
        let end = pos + marker.len();
        if end > data.len() {
            return None;
        }
        if &data[pos..end] == marker {
            return Some(pos);
        }
        pos += 1;
    }
    None
}

fn find_marker_offset(file: &mut File, marker: &[u8]) -> std::io::Result<Option<u64>> {
    let mut buffer = vec![0_u8; CHUNK_SIZE];
    let overlap = marker.len().saturating_sub(1);
    let mut valid_len = fill_buffer(file, &mut buffer, 0)?;
    let mut file_offset = 0_u64;

    loop {
        if let Some(pos) = find_marker_in_slice(&buffer[..valid_len], marker) {
            return Ok(Some(file_offset + pos as u64));
        }
        if valid_len < buffer.len() {
            return Ok(None);
        }

        let shift = valid_len - overlap;
        buffer.copy_within(shift..valid_len, 0);
        file_offset += shift as u64;
        valid_len = fill_buffer(file, &mut buffer, overlap)?;
    }
}

pub(crate) fn get_asa_version(exe_path: &Path) -> anyhow::Result<String> {
    let mut file = File::open(exe_path)?;
    let Some(offset) = find_marker_offset(&mut file, ARK_VERSION_MARKER)? else {
        return Err(anyhow::anyhow!(
            "Failed to find ArkVersion string in the executable"
        ));
    };

    file.seek(SeekFrom::Start(offset + ARK_VERSION_MARKER.len() as u64))?;

    let mut reader = BufReader::new(file);
    let mut version = String::new();
    let mut buf = [0_u8; 2];
    while reader.read_exact(&mut buf).is_ok() {
        let code_unit = u16::from_le_bytes(buf);
        if code_unit == 0 {
            break;
        }
        let ch = char::from_u32(u32::from(code_unit)).ok_or_else(|| {
            anyhow::anyhow!(
                "Failed to convert UTF-16 code unit while reading version: {code_unit:#06X}"
            )
        })?;
        version.push(ch);
    }

    Ok(version)
}

#[cfg(test)]
mod tests {
    use std::fs;
    use std::path::{Path, PathBuf};
    use std::time::{SystemTime, UNIX_EPOCH};

    use super::get_asa_version;

    struct TempFile(PathBuf);

    impl TempFile {
        fn new(name: &str, bytes: &[u8]) -> Self {
            let nanos = SystemTime::now()
                .duration_since(UNIX_EPOCH)
                .expect("system time should be after epoch")
                .as_nanos();
            let path = std::env::temp_dir().join(format!(
                "aasm-core-native-{name}-{}-{nanos}.bin",
                std::process::id()
            ));
            fs::write(&path, bytes).expect("write temp fixture");
            Self(path)
        }

        fn path(&self) -> &Path {
            &self.0
        }
    }

    impl Drop for TempFile {
        fn drop(&mut self) {
            let _ = fs::remove_file(&self.0);
        }
    }

    fn utf16z(value: &str) -> Vec<u8> {
        let mut out = Vec::new();
        for unit in value.encode_utf16() {
            out.extend_from_slice(&unit.to_le_bytes());
        }
        out.extend_from_slice(&[0, 0]);
        out
    }

    fn versioned_file(prefix: &[u8], version: &str) -> Vec<u8> {
        let mut bytes = prefix.to_vec();
        bytes.extend(utf16z("ArkVersion"));
        bytes.extend(utf16z(version));
        bytes.extend_from_slice(&[0, 1, 2, 3]);
        bytes
    }

    #[test]
    fn reads_utf16_version_after_marker() {
        let bytes = versioned_file(b"prefix bytes", "102.5");
        let file = TempFile::new("simple", &bytes);

        let version = get_asa_version(file.path()).expect("version should parse");
        assert_eq!(version, "102.5");
    }

    #[test]
    fn finds_marker_spanning_the_read_buffer_boundary() {
        let prefix = vec![b'x'; 1024 * 1024 - 5];
        let bytes = versioned_file(&prefix, "102.5.1");
        let file = TempFile::new("boundary", &bytes);

        let version = get_asa_version(file.path()).expect("version should parse");
        assert_eq!(version, "102.5.1");
    }

    #[test]
    fn missing_marker_returns_a_clear_error() {
        let bytes = [utf16z("NoMarkerHere"), utf16z("1.2.3")].concat();
        let file = TempFile::new("missing", &bytes);

        let error = get_asa_version(file.path()).expect_err("marker is missing");
        assert!(
            error
                .to_string()
                .contains("Failed to find ArkVersion string")
        );
    }

    #[test]
    fn invalid_utf16_code_unit_returns_an_error() {
        let mut bytes = utf16z("ArkVersion");
        bytes.extend_from_slice(&[0x00, 0xD8, 0x00, 0x00]);
        let file = TempFile::new("invalid-utf16", &bytes);

        let error = get_asa_version(file.path()).expect_err("surrogate is invalid");
        assert!(
            error
                .to_string()
                .contains("Failed to convert UTF-16 code unit")
        );
    }
}
