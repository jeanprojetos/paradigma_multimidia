from array import array
from pathlib import Path
import shutil
import subprocess

BASE_DIR = Path(r"C:\Users\jean\Desktop\ganhofade_lacofor")
OUTPUT_AUDIO = BASE_DIR / "audio_ganhofade.wav"

AUDIO_EXTENSIONS = {".mp3", ".wav", ".ogg", ".m4a", ".aac", ".flac", ".mpeg", ".mp4", ".wma"}

SAMPLE_RATE = 44100
CHANNELS = 1
GAIN = 1.5          # Ajuste o ganho conforme precisar (ex.: 1.0 = original, 1.5 = mais alto)
FADE_IN_SEC = 2.0
FADE_OUT_SEC = 2.0


def get_ffmpeg_exe() -> str:
    found = shutil.which("ffmpeg")
    if found:
        return found
    local_bin = Path(r"C:\Users\jean\Desktop\ffmpeg\bin\ffmpeg.exe")
    if local_bin.exists():
        return str(local_bin)
    raise FileNotFoundError("ffmpeg.exe não encontrado no PATH nem em C:\\Users\\jean\\Desktop\\ffmpeg\\bin")


def find_input_audio(directory: Path, output_file: Path) -> Path:
    if not directory.exists():
        raise FileNotFoundError(f"Pasta não encontrada: {directory}")

    candidates = sorted(
        p for p in directory.iterdir()
        if p.is_file()
        and p.resolve() != output_file.resolve()
        and p.suffix.lower() in AUDIO_EXTENSIONS
    )

    if not candidates:
        raise FileNotFoundError(f"Nenhum arquivo de áudio encontrado em: {directory}")

    return candidates[0]


def main() -> None:
    input_audio = find_input_audio(BASE_DIR, OUTPUT_AUDIO)
    print(f"Áudio de entrada encontrado: {input_audio.name}")

    ffmpeg_exe = get_ffmpeg_exe()

    # 1. Extrai áudio para PCM 16-bit signed little-endian (s16le) via stdout
    decode_cmd = [
        ffmpeg_exe,
        "-y",
        "-i", str(input_audio),
        "-f", "s16le",
        "-acodec", "pcm_s16le",
        "-ar", str(SAMPLE_RATE),
        "-ac", str(CHANNELS),
        "-",
    ]
    decoded = subprocess.run(decode_cmd, capture_output=True, check=True)

    # 2. Modifica o buffer in-place usando array('h') com laço for
    samples = array("h", decoded.stdout)
    total_samples = len(samples)
    total_frames = total_samples // CHANNELS

    fade_in_frames = int(FADE_IN_SEC * SAMPLE_RATE)
    fade_out_frames = int(FADE_OUT_SEC * SAMPLE_RATE)
    fade_out_start = max(0, total_frames - fade_out_frames)

    for frame_idx in range(total_frames):
        fade = 1.0

        if fade_in_frames > 0 and frame_idx < fade_in_frames:
            fade = min(fade, frame_idx / fade_in_frames)

        if fade_out_frames > 0 and frame_idx >= fade_out_start:
            remaining = max(0, total_frames - frame_idx)
            fade = min(fade, remaining / fade_out_frames)

        mult = GAIN * fade
        base_idx = frame_idx * CHANNELS

        for ch in range(CHANNELS):
            idx = base_idx + ch
            val = int(samples[idx] * mult)
            if val > 32767:
                val = 32767
            elif val < -32768:
                val = -32768
            samples[idx] = val

    # 3. Envia o PCM modificado de volta ao FFmpeg via stdin para gerar o WAV final
    encode_cmd = [
        ffmpeg_exe,
        "-y",
        "-f", "s16le",
        "-acodec", "pcm_s16le",
        "-ar", str(SAMPLE_RATE),
        "-ac", str(CHANNELS),
        "-i", "-",
        "-c:a", "pcm_s16le",
        str(OUTPUT_AUDIO),
    ]
    subprocess.run(encode_cmd, input=samples.tobytes(), check=True)
    print(f"Concluído! Arquivo salvo em: {OUTPUT_AUDIO}")


if __name__ == "__main__":
    main()