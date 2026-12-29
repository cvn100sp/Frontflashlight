# Front Flashlight Controller

A lightweight Android utility for controlling the extended front-facing flashlight LED on supported devices.

Unlike the standard camera flash, this application provides access to an additional SoC-controlled LED through the Linux sysfs interface.

## Features

- Control the extended front flashlight.
- Direct access to the device's LED sysfs interface.
- Root access support.
- Lightweight implementation.

## Requirements

- Android device with a supported front flashlight LED.
- Root access.
- Available sysfs interface:
  `/sys/devices/soc/soc:gpio_leds/front_flashlight`

## Usage

The front flashlight can be controlled through the following sysfs node:

```sh
# Turn on
echo 1 > /sys/devices/soc/soc:gpio_leds/front_flashlight

# Turn off
echo 0 > /sys/devices/soc/soc:gpio_leds/front_flashlight
```

Root permissions are required.

## Android Init Configuration

example init script:
```rc
service superCode /system/bin/superCode
    class main
    user root
    write /sys/class/leds/led:torch_0/brightness 0
    write /sys/class/leds/led:torch_0/brightness 1
    write /sys/devices/soc/soc:gpio_leds/front_flashlight 0
    write /sys/devices/soc/soc:gpio_leds/front_flashlight 1
```

**Note:** This configuration is device-specific. The sysfs paths and initialization timing may differ between devices.

## Compatibility

Currently intended for devices exposing the following sysfs interface:

`/sys/devices/soc/soc:gpio_leds/front_flashlight`

Other devices may require different sysfs paths or kernel support.

## Disclaimer

This project interacts directly with hardware interfaces. Use it at your own risk. Incorrect sysfs operations or incompatible configurations may cause unexpected behavior.
