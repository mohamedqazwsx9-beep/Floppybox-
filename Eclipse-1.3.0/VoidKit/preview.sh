#!/bin/bash
set -eo pipefail
node spin.cjs
node spin.cjs video | ffmpeg -y -loglevel error -f rawvideo -pix_fmt rgba -s 1040x564 -r 20 -i - -an -c:v libx264 -preset fast -crf 15 -pix_fmt yuv420p -movflags +faststart dist/Void-3D.mp4
ffmpeg -loglevel error -y -i dist/Void-3D.mp4 -filter_complex "[0:v]fps=15,scale=800:-2:flags=lanczos,split[a][b];[a]palettegen[p];[b][p]paletteuse=dither=none" -loop 0 dist/Void-3D.gif
ffprobe -v error -show_entries stream=width,height,duration,nb_frames -of csv=p=0 dist/Void-3D.mp4
node spin.cjs 0 --crate
node spin.cjs video --crate | ffmpeg -y -loglevel error -f rawvideo -pix_fmt rgba -s 1040x564 -r 20 -i - -an -c:v libx264 -preset fast -crf 15 -pix_fmt yuv420p -movflags +faststart dist/Void-Crate.mp4
