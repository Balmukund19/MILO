# Model inventory

This simulator includes the bundled ML Kit face detector through `com.google.mlkit:face-detection:16.1.7`. It is an SDK-packaged model rather than an independently fetched file. Source: Google's Maven repository, that exact coordinate. Purpose: local face detection. License/terms: https://developers.google.com/ml-kit/terms and the resolved Android dependency notices.

Exact packaged model filenames and SHA-256 values are in `docs/model-hashes.txt`; resolved Android artifact hashes are in `docs/dependency-hashes.txt`. Fourteen model assets are included by the bundled SDK, including `MFT_fssd_fastgray.pb`. They are included unchanged and never fetched by the app.

The offline model sources, exact revisions, URLs and SHA-256 checksums are locked in `models/sources.lock.json`; `scripts/fetch_models.py` verifies them before copying the assets into the app. The app does not download models at runtime.

- Qwen3.5-2B-GGUF, Q4_0, revision `7d26695454df6de5fbcce2e58681e62dae06ce43`: Qwen license. https://huggingface.co/Qwen/Qwen3.5-2B-GGUF
- Moonshine Tiny English INT8 and Kokoro INT8 English v0.19: model terms are retained with the upstream Sherpa-ONNX distributions. https://github.com/k2-fsa/sherpa-onnx
- sherpa-onnx Android runtime 1.12.14: Apache License 2.0. https://github.com/k2-fsa/sherpa-onnx
- llama.cpp source `d2e54583c7452353eb35d40431281f6ee984332f`: MIT License. https://github.com/ggml-org/llama.cpp
