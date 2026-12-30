#
# SPDX-FileCopyrightText: The LineageOS Project
# SPDX-License-Identifier: Apache-2.0
#

from __future__ import annotations

import json
from typing import Any

from extract_utils.file import File
from extract_utils.fixups_blob import BlobFixupCtx


def add_sdr_color_modes(
    ctx: BlobFixupCtx,
    file: File,
    file_path: str,
    *args: Any,
    **kwargs: Any,
):
    # Some calibrations only have NATIVE and HDR modes, but the HDR mode makes
    # the composer advertise DISPLAY_P3, which SurfaceFlinger then picks for SDR
    # content and the lookup fails. Reuse NATIVE so the colors don't change.
    with open(file_path, encoding='utf-8') as f:
        data = json.load(f)

    # Panels are the only objects at the top level, next to scalar metadata
    for modes in data.values():
        if not isinstance(modes, dict):
            continue

        for name in ('P3', 'sRGB'):
            if name in modes:
                continue

            modes[name] = {
                **modes['NATIVE'],
                'Applicability': {
                    'ColorPrimaries': name,
                    'GammaTransfer': 'sRGB',
                    'RenderIntent': 1,
                    'RenderIntentName': 'Standard',
                },
            }

    with open(file_path, 'w', encoding='utf-8') as f:
        json.dump(data, f, indent=4)
