use std::env;
use std::process;

fn run() -> Result<(), String> {
    println!("cargo:rerun-if-env-changed=AASM_PACKAGE_VERSION");
    let mut res = winres::WindowsResource::new();
    let version = env::var("AASM_PACKAGE_VERSION")
        .ok()
        .filter(|value| !value.trim().is_empty())
        .or_else(|| env::var("CARGO_PKG_VERSION").ok())
        .ok_or_else(|| "missing AASM_PACKAGE_VERSION and CARGO_PKG_VERSION".to_string())?;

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
