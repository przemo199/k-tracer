# k-tracer

[![CI](https://github.com/przemo199/k-tracer/actions/workflows/ci.yaml/badge.svg)](https://github.com/przemo199/k-tracer/actions/workflows/ci.yaml)

A Kotlin implementation of Jamis Buck's [_The Ray Tracer Challenge_](http://raytracerchallenge.com/), built with the [Kotlin Toolchain](https://github.com/JetBrains/kotlin-toolchain) and leveraging modern Kotlin value classes, parallel rendering, and a strict YAML scene loader.

![Cover scene](rendered_images/cover.png)

## Features

- **Primitives & Transforms:** `Point`, `Vector`, `Color`, `Coordinates`, `Light`, 4×4 `Matrix` with cached inverse and transpose, transform factories (`translation`, `scaling`, `rotationX/Y/Z`, `shearing`, `viewTransform`), and Kotlin value classes (`-Xfull-value-classes`, `-Xvalhalla-value-classes`).
- **Shapes & Acceleration:** `Sphere`, `Plane`, `Cube`, `Cylinder` (open/closed, truncated), `Cone` (open/closed, truncated), `Triangle`, hierarchical `Group` with `BoundingBox` (AABB) BVH subdivision, and `ConstructiveSolidGeometry` (CSG `union`, `intersection`, `difference`).
- **Shading & Optics:** Phong illumination, multiple point lights, per-material `castsShadow` toggle, hard shadows, reflections, refractions with Snell's law + Schlick Fresnel approximation, and bounded recursion (`MAX_REFLECTION_ITERATIONS = 6`).
- **Patterns & Textures:** 3D patterns (`StripePattern`, `GradientPattern`, `RingPattern`, `CheckerPattern`, nested `ComplexPattern`), UV mappings (`PlanarMapping`, `SphericalMapping`, `CylindricalMapping`, `CubeFace`), UV patterns (`UvCheckers`, `UvAlignCheck`, `UvImage` PNG/JPEG), `TextureMap`, and `CubeMap`.
- **Parallel Rendering:** Serial and parallel rendering modes with per-thread `ThreadLocal` `Intersections` scratch buffers and live progress reporting.
- **YAML Scene Loader & CLI:** Strict typed YAML parser (`kotlinx.serialization` + [kotaml](https://github.com/Heapy/kotaml)) with `file:line:column` error reporting, named `define` / `extend` inheritance, relative texture resolution, and PNG output via `scrimage`.

## Prerequisites

No Gradle installation is required. The project is built with the [Kotlin Toolchain](https://github.com/JetBrains/kotlin-toolchain) (configured in `project.yaml`, `common.module-template.yaml`, and `module.yaml`), and the `./kotlin` (`kotlin.bat` on Windows) wrapper automatically provisions the toolchain and **Kotlin `2.5.0`**. Because the project currently targets **JDK `28`** early-access preview features (Valhalla value classes), install a local JDK 28 build and point `JAVA_HOME` at it (early-access JDKs cannot be auto-downloaded by the toolchain).

IntelliJ IDEA requires the [Kotlin Toolchain plugin](https://plugins.jetbrains.com/plugin/31850-kotlin-toolchain).

## Quick Start

### Run Directly

```sh
./kotlin run -m k-tracer --jvm-args="--enable-preview" -- scenes/cover.yaml out/cover.png
```

On Windows PowerShell or cmd, use `.\kotlin.bat` instead of `./kotlin`. The example scenes in `scenes/` render at 4K, which takes a while — lower the camera's `width`/`height` in a copy for a quick preview.

### Package & Run Executable JAR

```sh
./kotlin package
java --enable-preview -jar build/tasks/_k-tracer_executableJarJvm/k-tracer-jvm-executable.jar scenes/cover.yaml out/cover.png
```

### CLI Usage

```text
Usage: ktracer [<options>] <scenepath> <imageoutputpath>

  Render a scene to an image

Options:
  -r, --rendering-mode=(SERIAL|PARALLEL)  Rendering mode [default: PARALLEL]
  -h, --help                              Show this message and exit

Arguments:
  <scenepath>        YAML scene file to render
  <imageoutputpath>  Where to write the rendered PNG image
```

Example scenes in `scenes/`: `cover.yaml`, `cylinders.yaml`, `metal.yaml`, `reflect_refract.yaml`, `refraction.yaml`, `shadow_puppets.yaml`, `table.yaml`, `textures.yaml`, and `three_sphere_scene.yaml`.

> **YAML Scene Schema Scope:** Additional library primitives (`Triangle`, `Group` BVH, `ConstructiveSolidGeometry`, `ComplexPattern`) are available directly in the Kotlin API and are not yet exposed in the YAML scene schema.

## Scene Files

Scenes use the YAML format from the book: a list of entries that either `add` something to the scene or `define` a reusable material, transform, or color.

```yaml
- add: camera
  width: 800
  height: 600
  field-of-view: 1.05
  from: [0, 1.5, -5]
  to: [0, 1, 0]
  up: [0, 1, 0]

- add: light
  at: [-10, 10, -10]
  intensity: [1, 1, 1]

- define: glass-material
  value:
    color: [0.1, 0.1, 0.1]
    transparency: 0.9
    refractive-index: 1.5
    reflective: 0.9

- add: plane
  material:
    pattern:
      type: checkers
      colors: [[1, 1, 1], [0, 0, 0]]

- add: sphere
  material: glass-material
  transform:
    - [scale, 0.5, 0.5, 0.5]
    - [translate, 0, 1, 0]
```

- **Shapes:** `plane`, `sphere`, `cube`, and `cylinder`/`cone` (with optional `min`, `max`, `closed`). Any shape can set `shadow: false`.
- **Transforms** apply in list order: `scale`, `translate` (x, y, z), `rotate-x`/`-y`/`-z` (radians), or the name of a defined transform.
- **Materials:** `color`, `pattern`, `ambient`, `diffuse`, `specular`, `shininess`, `reflective`, `transparency`, `refractive-index`, `casts-shadow`. A defined or inline material can `extend` another defined material.
- **Patterns:** `stripes`, `gradient`, `rings`, `checkers`, each with two `colors` and an optional `transform`.
- **Texture maps:** `type: map` with a `mapping` (`planar`, `spherical`, `cylindrical`), an optional `transform`, and a `uv_pattern`:
  - `checkers` with `width`, `height`, and two `colors`;
  - `align_check` with `colors` `main`, `ul`, `ur`, `bl`, `br`;
  - `image` with a PNG or JPEG `file`, relative to the scene file.

  `mapping: cube` takes one UV pattern per face instead: `left`, `front` (+z), `right`, `back`, `up`, and `down`. As in the book, faces are upright when seen from inside the cube (a skybox), so from outside they appear mirrored.

  ```yaml
  pattern:
    type: map
    mapping: spherical
    uv_pattern:
      type: image
      file: textures/earth.png
  ```

More examples are in [`scenes/`](scenes).

## Development & Benchmarking

```sh
# Build and test (unit tests + 9 golden image tests; `--enable-preview` is configured in common.module-template.yaml)
./kotlin build
./kotlin test
./kotlin test -m k-tracer --include-classes 'org.example.ktracer.shapes.SphereTest'

# Regenerate golden PNG references after intentional rendering changes
UPDATE_GOLDEN=1 ./kotlin test -m k-tracer --include-classes 'org.example.ktracer.GoldenImageTest'

# Package executable JAR
./kotlin package

# Run JMH microbenchmarks (Windows, pinned to two physical cores)
scripts\bench.cmd --save-baseline before
scripts\bench.cmd --baseline before
scripts\bench.cmd Intersect -p case=cube/hit --baseline before
```

Contributor and AI-agent guidelines — toolchain details, code conventions, golden-image testing, and benchmarking rules — are in [AGENTS.md](AGENTS.md).

## Project Architecture

```text
k-tracer/
├── src/org/example/ktracer/  # Core ray tracer library, YAML scene loader, and CLI entry (KTracer.kt)
├── test/                     # Unit tests, scene-loader tests, and golden-image parity test
├── testResources/golden/     # 9 golden PNG references
├── benchmarks/               # JMH microbenchmark suite and launcher
├── rendered_images/          # Full-resolution PNG renders of the example scenes
├── scenes/                   # 9 YAML example scenes
└── scripts/                  # Windows core-pinned JMH benchmark runner (bench.cmd)
```

## Examples

![Reflect and refract scene](rendered_images/reflect_refract.png)

![Textures scene](rendered_images/textures.png)

![Refraction scene](rendered_images/refraction.png)

![Metal scene](rendered_images/metal.png)

![Cylinders scene](rendered_images/cylinders.png)

![Table scene](rendered_images/table.png)

![Three sphere scene](rendered_images/three_sphere_scene.png)

![Shadow puppets scene](rendered_images/shadow_puppets.png)

## Related Implementations

| Repository | Language / Runtime | Highlights |
| --- | --- | --- |
| [ray-tracer-challenge-rs](https://github.com/przemo199/ray-tracer-challenge-rs) | Rust | Const-generic matrices, extensible trait objects, `rayon` parallelism, zero `unsafe` |
| **k-tracer** *(this repo)* | Kotlin / JVM | Kotlin Toolchain, value classes, BVH `Group` & CSG, JMH benchmarks |
| [bun-tracer](https://github.com/przemo199/bun-tracer) | TypeScript / Bun AOT | `bun compile` AOT optimization, `SharedArrayBuffer` workers, BVH `Group` & CSG |
