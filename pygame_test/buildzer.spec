[app]

title = TCL Pygame Test
package.name = tclpygame
package.domain = com.tclpython

source.dir = .
source.include_exts = py,png,jpg

version = 1.0

requirements = python3,pygame-ce

orientation = landscape
fullscreen = 1

android.api = 35
android.minapi = 24
android.ndk_api = 24

android.accept_sdk_license = True
android.archs = arm64-v8a

p4a.local_recipes = ./p4a-recipes
p4a.bootstrap = sdl2

[buildozer]

log_level = 2
warn_on_root = 1
