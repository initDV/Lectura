#!/usr/bin/env python3
"""Adapt pinned upstream *plumbing*, not the model, sampler, or decoder, for an offline JNI benchmark."""
from pathlib import Path
import sys

root = Path(sys.argv[1])


def replace(text, old, new):
    assert text.count(old) == 1, old
    return text.replace(old, new, 1)

# Keep the upstream lock for the remaining dependencies; cargo only prunes the unused graph.
manifest = root / 'Cargo.toml'
s = manifest.read_text()
s = replace(s, '[[bin]]\nname = "pocket-tts"\npath = "src/main.rs"',
            '[lib]\nname = "estelle_rust_engine"\npath = "src/bridge.rs"\ncrate-type = ["cdylib"]')
s = replace(s, 'features = ["hf", "audio"]', 'features = []')
drop = ('axum', 'clap', 'hf-hub', 'reqwest', 'sentencepiece', 'sha2', 'symphonia', 'tempfile', 'tokio', 'tokio-stream', 'tower-http')
manifest.write_text('\n'.join(line for line in s.splitlines() if not line.startswith(tuple(x+' = ' for x in drop)))+'\n')

model = root / 'src/model.rs'
s = model.read_text()
s = replace(s, 'MimiEnc, TTSModel, TTSState', 'TTSModel, TTSState')
s = replace(s, '    pub origin: Origin,\n', '')
s = replace(s, '    encoder: Option<MimiEnc<Q>>,\n', '')
s = replace(s, '    has_voice_cloning: bool,\n', '')
s = replace(s, 'pub fn load(config: Config, origin: Origin, options: &LoadOptions)',
            'pub fn load(config: Config, _origin: Origin, options: &LoadOptions)')
s = replace(s, '        let mut has_voice_cloning = true;\n', '')
s = replace(s, '                    has_voice_cloning = false;\n', '')
a, b = s.index('        let has_encoder = '), s.index('        drop(weights);')
s = s[:a]+s[b:]
s = replace(s, '            origin,\n', '')
s = replace(s, '            encoder,\n', '')
s = replace(s, '            has_voice_cloning,\n', '')
a = s.index('    /// Port of `get_state_for_audio_prompt`')
b = s.rindex('\n    ///', a, s.index('    fn import_state('))
s = s[:a]+'''    pub(crate) fn set_seed(&self, seed: u64) {
        self.rng.lock().unwrap_or_else(|e| e.into_inner()).set_seed(seed);
    }
'''+s[b:]
s = replace(s, '    fn import_state(', '    pub(crate) fn import_state(')
model.write_text(s)
rng = root / 'src/rng.rs'
rng.write_text(replace(rng.read_text(), '    fn draw(&mut self)', '''    pub(crate) fn set_seed(&mut self, seed: u64) {
        self.rng = rand::rngs::StdRng::seed_from_u64(seed);
    }

    fn draw(&mut self)'''))
(root/'src/download.rs').write_text('''use anyhow::{Result, ensure};
use std::path::PathBuf;

pub fn download_if_necessary(path: &str) -> Result<PathBuf> {
    let path = PathBuf::from(path);
    ensure!(path.is_absolute() && path.is_file(), "a local model file is required: {}", path.display());
    Ok(path)
}
''')
tok = root / 'src/tokenizer.rs'
s = tok.read_text()
s = s[:s.index('pub enum Tokenizer')]+'''pub struct Tokenizer(Box<tokenizers::Tokenizer>);

impl Tokenizer {
    pub fn load(n_bins: usize, path: &str, kind: &str) -> Result<Self> {
        if kind != "tokenizers" && kind != "json" { bail!("JSON tokenizer required"); }
        let path = crate::download::download_if_necessary(path)?;
        let tokenizer = tokenizers::Tokenizer::from_file(&path)
            .map_err(|e| anyhow::anyhow!("{e}"))?
            .with_context(|| format!("cannot load {}", path.display()))?;
        if tokenizer.get_vocab_size(true) != n_bins { bail!("wrong tokenizer vocabulary size"); }
        Ok(Self(Box::new(tokenizer)))
    }

    pub fn encode(&self, text: &str) -> Result<Vec<u32>> {
        Ok(self.0.encode(text, true).map_err(|e| anyhow::anyhow!("{e}"))?.get_ids().to_vec())
    }

    pub fn decode(&self, ids: &[u32]) -> Result<String> {
        self.0.decode(ids, true).map_err(|e| anyhow::anyhow!("{e}"))
    }
}

'''+s[s.index('/// The tokenizer as xn-ptts') :]
tok.write_text(s)
