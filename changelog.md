# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](http://keepachangelog.com/en/1.0.0/)
and this project adheres to [Semantic Versioning](http://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Changed

- **Java 11 or later is required** (GraphStream 2.0 runs on Java 8).

### Added

- Labels on several lines: a `\n` in `ui.label` starts a new line.
- `Automatic-Module-Name: gs.ui.swing` in the jar manifest, for use with the
  Java module system.

### Fixed

- Mouse picking was offset on high density (HiDPI) screens (gs-core#301,
  gs-core#360, #15).
- A node frozen with `layout.frozen` was unfrozen after being dragged with the
  mouse (gs-core#79).
- `SwingFileSinkImages` threw `NullPointerException` when an image was
  produced before `begin()` (#18).
- `ClassCastException` when `ui.color` was not a `Float` (for example a `Double`).
- `text-offset` and `text-padding` were wrong on the Y axis.
- Changes of `ui.points` after the first frame were ignored.
- Setting a label to `null` or an empty text did not clear it.
- A shortcut manager that does not extend `DefaultShortcutManager` threw
  `ClassCastException` when the frame was opened or closed, and a shortcut
  manager set after the frame was opened did not get the keys typed in it
  (gs-core#326).
