#!/system/bin/sh
#
# SPDX-FileCopyrightText: The LineageOS Project
# SPDX-License-Identifier: Apache-2.0
#

set -o pipefail

TARGET_SLOT="$1"

# defs
DISPLAY_PATH=/sys/module/msm_drm/parameters/dsi_display0
FIRMWARE_PATH=/postinstall/etc/firmware
PARTITION_PATH=/dev/block/by-name

if ! display=$(cat "$DISPLAY_PATH"); then
    echo "Failed to read display identifier from $DISPLAY_PATH" >&2
    exit 1
fi

display=$(printf '%s' "$display" | sed 's/^[^,]*,//; s/:.*//; s/[[:space:]]*$//')
if [ -z "$display" ]; then
    echo "Display identifier is empty" >&2
    exit 1
fi

firmware_dir="$FIRMWARE_PATH/$display"
if [ ! -e "$firmware_dir" ]; then
    exit 0
fi

# Check if partitions do exists inside $firmware_dir
for partition in xbl xbl_config; do
    image="$firmware_dir/$partition.img"
    if [ ! -e "$image" ]; then
        echo "Firmware image missing: $image" >&2
        exit 1
    fi
done

# Compute target slot suffix.
if [ "$TARGET_SLOT" = "0" ]; then
    slot=_a
elif [ "$TARGET_SLOT" = "1" ]; then
    slot=_b
else
    echo "Unknown target slot $1" >&2
    exit 1
fi

# Flash partitions
for partition in xbl xbl_config; do
    image="$firmware_dir/$partition.img"
    target="$PARTITION_PATH/$partition$slot"
    if ! dd if="$image" of="$target" bs=1M conv=fsync; then
        echo "Failed to write firmware to $target" >&2
        exit 1
    fi
done

exit 0
