# OMERO IJ Loader

An [ImageJ plugin](https://imagej.net/) to load images and ROIs from
an [OMERO](https://www.openmicroscopy.org/omero/) server directly into [ImageJ](https://imagej.net/).

## Description

The OMERO IJ Loader is a Java-based ImageJ plugin that bridges [OMERO](https://www.openmicroscopy.org/omero/) and
[ImageJ](https://imagej.net/), enabling users to browse an OMERO server and load images and regions of interest (ROIs)
into a running ImageJ instance through a graphical interface.

### Features

- **Connect to OMERO**: Log in to an OMERO server and browse projects, datasets, and images.
- **Load images**: Transfer image data (8-bit, 16-bit, and float) from OMERO to ImageJ, including channel colors/names,
  spatial calibration, and acquisition metadata.
- **Load ROIs**: Convert OMERO ROIs (rectangles, ellipses, polygons, etc.) into ImageJ ROIs.
- **Save ROIs**: Save ImageJ ROIs to OMERO images.
- **Delete ROIs**: Delete OMERO ROIs.
- ROIs can be handled through the Roi Manager or the current image overlay.

## Requirements

- **Java**: JDK 11 or higher
- **OMERO server**: A running OMERO instance (>= 5.6)
- **Maven**: 3.6+ (for building)

### Dependencies

| Dependency                                                                  | Version |
|-----------------------------------------------------------------------------|---------|
| [simple-omero-client](https://github.com/GReD-Clermont/simple-omero-client) | 5.19.0  |
| [ImageJ](https://imagej.net/)                                               | 1.53f   |

## Building

```bash
mvn clean package
```

This produces a JAR with the plugin:

```
target/omero_loader-plugin-0.0.1-SNAPSHOT.jar
```

## Usage

### Plugin

When starting ImageJ, the plugin will be automatically loaded. You can access it from the menu:

```
Plugins > OMERO > Load data
```

## Project Structure

```
fr.igred
├── ij
│   ├── gui         — GUI components (main window, connection dialog)
│   ├── omero       — Service layer bridging OMERO and ImageJ
│   ├── plugin      — ImageJ plugin entry point
└── omero           — OMERO service layer
```

## License

This project is licensed under the [GNU General Public License v2.0+](LICENSE).

## Authors

- **Pierre Pouchin** — [iGReD](https://www.gred-clermont.fr) (INSERM U1103 / CNRS UMR 6293 / UCA)

## Links

- **Repository**: <https://github.com/GReD-Clermont/omero_loader-plugin>
- **Issues**: <https://github.com/GReD-Clermont/omero_loader-plugin/issues>
- **Image.sc Forum**: <https://forum.image.sc/tag/omero>
