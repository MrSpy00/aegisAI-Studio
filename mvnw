#!/usr/bin/env sh
if command -v mvn >/dev/null 2>&1; then
  exec mvn "$@"
elif [ -x "$HOME/.m2/wrapper/dists/apache-maven-3.9.9/8e74001100ff70d6af083c5511fcc5ec49282d7017cde82c3698eee8fdf86698/bin/mvn" ]; then
  exec "$HOME/.m2/wrapper/dists/apache-maven-3.9.9/8e74001100ff70d6af083c5511fcc5ec49282d7017cde82c3698eee8fdf86698/bin/mvn" "$@"
else
  echo "Maven not found. Please install Apache Maven 3.9+." >&2
  exit 1
fi
