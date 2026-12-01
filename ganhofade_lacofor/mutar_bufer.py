from array import array


def mutar_bufer(
    samples: array,
    sample_rate: int,
    channels: int,
    gain: float = 1.5,
    fade_in_sec: float = 2.0,
    fade_out_sec: float = 2.0,
) -> array:
    total_samples = len(samples)
    total_frames = total_samples // channels

    fade_in_frames = int(fade_in_sec * sample_rate)
    fade_out_frames = int(fade_out_sec * sample_rate)
    fade_out_start = max(0, total_frames - fade_out_frames)

    for frame_idx in range(total_frames):
        fade = 1.0

        if fade_in_frames > 0 and frame_idx < fade_in_frames:
            fade = min(fade, frame_idx / fade_in_frames)

        if fade_out_frames > 0 and frame_idx >= fade_out_start:
            remaining = max(0, total_frames - frame_idx)
            fade = min(fade, remaining / fade_out_frames)

        mult = gain * fade
        base_idx = frame_idx * channels

        for ch in range(channels):
            idx = base_idx + ch
            val = int(samples[idx] * mult)
            if val > 32767:
                val = 32767
            elif val < -32768:
                val = -32768
            samples[idx] = val

    return samples