//! CI bench only. Pocket TTS v4.0.1 inference with the public French preset; no remote I/O.
#![allow(dead_code)]
mod config;
mod defaults;
mod download;
mod model;
mod rng;
mod text;
mod tokenizer;
mod weights;

use anyhow::{Context, Result, ensure};
use std::ffi::{CStr, c_char};
use std::panic::{AssertUnwindSafe, catch_unwind};
use std::path::{Path, PathBuf};
use std::ptr;
use std::sync::{OnceLock, atomic::AtomicBool};

type Backend = xn::Unquantized<f32, xn::CpuDevice>;
const RATE: usize = 24_000;
const LIMIT: usize = RATE * 90;
static THREADS: OnceLock<usize> = OnceLock::new();

pub struct Session {
    model: model::TtsModel<Backend>,
    voice: model::VoiceState<Backend>,
}

#[repr(C)]
pub struct Pcm {
    data: *mut f32,
    count: usize,
}

fn load(dir: &Path, threads: usize) -> Result<Session> {
    ensure!(dir.is_absolute() && (1..=4).contains(&threads), "invalid model directory or threads");
    ensure!(*THREADS.get_or_init(|| { xn::set_num_threads(threads); threads }) == threads, "threads already set");
    let yaml = config::CONFIGS.iter().find(|(name,_)| *name == "french").context("missing French configuration")?.1;
    let mut c = config::Config::parse(yaml)?;
    c.weights_path = Some(file(dir, "model.safetensors")?.to_string_lossy().into_owned());
    c.weights_path_without_voice_cloning = None;
    let preset = file(dir, "estelle.safetensors")?;
    c.flow_lm.lookup_table.tokenizer_path = file(dir, "tokenizer.json")?.to_string_lossy().into_owned();
    let model = model::TtsModel::<Backend>::load(c, config::Origin::Language("french".into()), &model::LoadOptions::default())?;
    ensure!(model.sample_rate() == RATE, "not the French 24 kHz model");
    let voice = model.import_state(&preset)?;
    ensure!(voice.len() != 0, "empty Estelle preset");
    Ok(Session { model, voice })
}

fn file(dir: &Path, name: &str) -> Result<PathBuf> {
    let file = dir.join(name);
    ensure!(file.is_file(), "missing local file {name}");
    Ok(file)
}

// Error buffer is owned by JNI. All calls are synchronous and panic-contained.
unsafe fn guarded<T>(error: *mut c_char, size: usize, run: impl FnOnce() -> Result<T>) -> Option<T> {
    let msg = match catch_unwind(AssertUnwindSafe(run)) {
        Ok(Ok(value)) => return Some(value),
        Ok(Err(e)) => format!("{e:#}"),
        Err(_) => "Pocket TTS Rust panicked".to_owned(),
    };
    if !error.is_null() && size != 0 {
        let msg = msg.bytes().take(size-1).map(|b| if b.is_ascii_graphic() || b == b' ' { b } else { b'?' }).collect::<Vec<_>>();
        unsafe { ptr::copy_nonoverlapping(msg.as_ptr(), error.cast::<u8>(), msg.len()); error.add(msg.len()).write(0); }
    }
    None
}

#[unsafe(no_mangle)]
pub unsafe extern "C" fn bench_estelle_open(dir: *const c_char, threads: usize, error: *mut c_char, size: usize) -> *mut Session {
    unsafe { guarded(error, size, || {
        ensure!(!dir.is_null(), "missing directory");
        Ok(Box::into_raw(Box::new(load(Path::new(CStr::from_ptr(dir).to_str()?), threads)?)))
    }) }.unwrap_or(ptr::null_mut())
}

#[unsafe(no_mangle)]
pub unsafe extern "C" fn bench_estelle_speak(session: *mut Session, text: *const c_char, seed: u64, pcm: *mut Pcm, error: *mut c_char, size: usize) -> i32 {
    i32::from(unsafe { guarded(error, size, || {
        let s = session.as_ref().context("engine closed")?;
        ensure!(!text.is_null() && !pcm.is_null(), "missing request");
        let text = CStr::from_ptr(text).to_str()?;
        ensure!(!text.trim().is_empty(), "empty French phrase");
        let mut samples = Vec::new();
        s.model.set_seed(seed);
        s.model.generate_audio_stream(&s.voice, text, defaults::MAX_TOKEN_PER_CHUNK, None, &AtomicBool::new(false), &mut |block| {
            ensure!(block.len() <= LIMIT - samples.len(), "phrase exceeds the PCM bound");
            samples.extend_from_slice(block);
            Ok(())
        })?;
        ensure!(!samples.is_empty(), "empty Rust rendering");
        let count = samples.len();
        pcm.write(Pcm { data: Box::into_raw(samples.into_boxed_slice()).cast(), count });
        Ok(())
    }) }.is_some())
}

#[unsafe(no_mangle)]
pub unsafe extern "C" fn bench_estelle_release_pcm(data: *mut f32, count: usize) {
    if !data.is_null() { unsafe { drop(Box::from_raw(ptr::slice_from_raw_parts_mut(data, count))); } }
}

#[unsafe(no_mangle)]
pub unsafe extern "C" fn bench_estelle_close(handle: *mut Session) {
    if !handle.is_null() { unsafe { drop(Box::from_raw(handle)); } }
}
