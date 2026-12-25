use jni::objects::{JClass, JString};
use jni::sys::{jboolean, jfloat, jstring, JNI_FALSE, JNI_TRUE};
use jni::JNIEnv;
use serde::{Deserialize, Serialize};

#[derive(Serialize, Deserialize, Clone)]
pub struct Tap {
    pub x: i32,
    pub y: i32,
    pub delay_ms: u32,
}

#[derive(Serialize, Deserialize, Clone)]
pub struct Macro {
    pub name: String,
    pub keycode: i32, // KeyEvent.KEYCODE_*
    #[serde(default)]
    pub repeat: bool,
    #[serde(default = "default_repeat_ms")]
    pub repeat_ms: u32,
    pub taps: Vec<Tap>,
}

fn default_repeat_ms() -> u32 { 100 }

#[derive(Serialize, Deserialize, Clone)]
pub struct Profile {
    pub package: String,
    #[serde(default)]
    pub priority_high: bool,
    #[serde(default)]
    pub governor_perf: bool,
    #[serde(default)]
    pub dnd: bool,
    #[serde(default = "default_true")]
    pub macros_enabled: bool,
}

fn default_true() -> bool { true }

#[derive(Serialize, Deserialize, Clone, Default)]
pub struct Config {
    #[serde(default)]
    pub profiles: Vec<Profile>,
    #[serde(default)]
    pub macros: Vec<Macro>,
    #[serde(default)]
    pub whitelist: Vec<String>,
    #[serde(default)]
    pub overlay_x: i32,
    #[serde(default)]
    pub overlay_y: i32,
}

fn to_jstring(env: &mut JNIEnv, s: String) -> jstring {
    env.new_string(s)
        .map(|j| j.into_raw())
        .unwrap_or(std::ptr::null_mut())
}

fn from_jstring(env: &mut JNIEnv, s: JString) -> String {
    env.get_string(&s).map(|j| j.into()).unwrap_or_default()
}

#[no_mangle]
pub extern "system" fn Java_com_example_gamebooster_RustCore_loadConfig(
    mut env: JNIEnv,
    _c: JClass,
    path: JString,
) -> jstring {
    let p = from_jstring(&mut env, path);
    let cfg = std::fs::read_to_string(&p)
        .ok()
        .and_then(|t| serde_json::from_str::<Config>(&t).ok())
        .unwrap_or_default();
    to_jstring(&mut env, serde_json::to_string(&cfg).unwrap_or_else(|_| "{}".into()))
}

#[no_mangle]
pub extern "system" fn Java_com_example_gamebooster_RustCore_saveConfig(
    mut env: JNIEnv,
    _c: JClass,
    path: JString,
    json: JString,
) -> jboolean {
    let p = from_jstring(&mut env, path);
    let j = from_jstring(&mut env, json);
    match serde_json::from_str::<Config>(&j)
        .ok()
        .and_then(|c| serde_json::to_string_pretty(&c).ok())
        .and_then(|t| std::fs::write(&p, t).ok())
    {
        Some(_) => JNI_TRUE,
        None => JNI_FALSE,
    }
}

/// Parse `dumpsys SurfaceFlinger --latency` output into an instantaneous FPS.
/// Format: first line = refresh period (ns), then rows of
/// "desired actual ready" ns. Returns -1.0 when there is no usable data.
#[no_mangle]
pub extern "system" fn Java_com_example_gamebooster_RustCore_parseFps(
    mut env: JNIEnv,
    _c: JClass,
    sample: JString,
) -> jfloat {
    let s = from_jstring(&mut env, sample);
    let mut times: Vec<u64> = Vec::new();
    let mut lines = s.lines();
    let _period = lines.next();

    for line in lines {
        let mut it = line.split_whitespace();
        let _desired = it.next();
        let actual = it.next().and_then(|v| v.parse::<u64>().ok());
        if let Some(a) = actual {
            if a > 0 && a != u64::MAX && a != 0x7fff_ffff_ffff_ffff {
                times.push(a);
            }
        }
    }

    times.sort_unstable();
    times.dedup();
    if times.len() < 2 {
        return -1.0;
    }
    let span = times[times.len() - 1] - times[0];
    if span == 0 {
        return -1.0;
    }
    let fps = (times.len() - 1) as f64 * 1_000_000_000.0 / span as f64;
    (fps as f32).clamp(0.0, 1000.0)
}

#[no_mangle]
pub extern "system" fn Java_com_example_gamebooster_RustCore_version(
    mut env: JNIEnv,
    _c: JClass,
) -> jstring {
    to_jstring(&mut env, env!("CARGO_PKG_VERSION").to_string())
}
