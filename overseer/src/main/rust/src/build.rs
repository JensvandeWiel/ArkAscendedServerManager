use std::env;
use std::process;

/// The numeric version the manager reads. It has no room for a suffix such as `-rc1`.
fn numeric_version(version: &str) -> Result<u64, String> {
    let core = version.split(['-', '+']).next().unwrap_or_default();
    let mut parts = core.split('.');
    let mut numeric = 0_u64;
    for _ in 0..3 {
        let part: u16 = parts
            .next()
            .and_then(|part| part.parse().ok())
            .ok_or_else(|| format!("'{version}' is not a version such as 1.2.3"))?;
        numeric = (numeric << 16) | u64::from(part);
    }
    Ok(numeric << 16)
}

fn run() -> Result<(), String> {
    println!("cargo:rerun-if-env-changed=AASM_PACKAGE_VERSION");
    let mut res = winres::WindowsResource::new();
    let version = env::var("AASM_PACKAGE_VERSION")
        .ok()
        .filter(|value| !value.trim().is_empty())
        .or_else(|| env::var("CARGO_PKG_VERSION").ok())
        .ok_or_else(|| "missing AASM_PACKAGE_VERSION and CARGO_PKG_VERSION".to_string())?;
    // Without this it is the version in Cargo.toml, whatever is released.
    let numeric = numeric_version(&version)?;
    res.set_version_info(winres::VersionInfo::FILEVERSION, numeric);
    res.set_version_info(winres::VersionInfo::PRODUCTVERSION, numeric);

    let win_version = if version.matches('.').count() == 2 {
        format!("{version}.0")
    } else {
        version
    };

    res.set("FileVersion", &win_version);
    res.set("ProductVersion", &win_version);
    res.set("ProductName", "AASM Overseer");
    res.set(
        "FileDescription",
        "Overseer captures and manages the output and lifecycle of an ARK server",
    );

    res.compile()
        .map_err(|err| format!("failed to compile Windows resource: {err}"))
}

fn main() {
    if let Err(err) = run() {
        eprintln!("cargo:warning={err}");
        eprintln!("{err}");
        process::exit(1);
    }
}
