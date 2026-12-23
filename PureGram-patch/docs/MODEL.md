# Model

The build script fetches GantMan/nsfw_model 1.2.0, MobileNet V2 140x224, distributed under MIT. Source: https://github.com/GantMan/nsfw_model

The expected TensorFlow Lite contract is float32 input [1,224,224,3], RGB values normalized to 0..1, and float32 output [1,5] in this order: drawings, hentai, neutral, porn, sexy.

Only porn and hentai contribute to the explicit-adult option. sexy contributes only when the separate suggestive-content option is enabled. No violence, graphic-content, drugs/tobacco, alcohol or gambling classes are present in this model. The current app uses a fixed threshold of 0.82.

Run bash scripts/fetch_model.sh to fetch the model into app/src/main/assets/models/nsfw.tflite. The script checks published hash fragments; this is weaker than pinning a full SHA-256 digest. Verify and pin a full digest before production distribution. Preserve the upstream model's license notice when redistributing it.
