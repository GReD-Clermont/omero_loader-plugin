/*
 *  Copyright (C) 2020-2026 GReD
 *
 * This program is free software; you can redistribute it and/or modify it under
 * the terms of the GNU General Public License as published by the Free Software
 * Foundation; either version 2 of the License, or (at your option) any later
 * version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT
 * ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS
 * FOR A PARTICULAR PURPOSE. See the GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License along with
 * this program; if not, write to the Free Software Foundation, Inc., 51 Franklin
 * Street, Fifth Floor, Boston, MA 02110-1301, USA.
 */

package fr.igred.omero.ij.loader;

import fr.igred.omero.IntegratedClient;
import fr.igred.omero.OMEROException;
import fr.igred.omero.exception.AccessException;
import fr.igred.omero.exception.OMEROServerError;
import fr.igred.omero.exception.ServiceException;
import fr.igred.omero.repository.DatasetWrapper;
import ij.ImagePlus;
import ij.gui.Roi;

import java.io.File;
import java.io.IOException;
import java.io.Serializable;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileAttribute;
import java.util.List;
import java.util.concurrent.ExecutionException;

import static fr.igred.omero.roi.ROIWrapper.fromImageJ;
import static fr.igred.omero.roi.ROIWrapper.toImageJ;
import static java.nio.file.Files.createTempDirectory;
import static java.nio.file.attribute.PosixFilePermissions.asFileAttribute;
import static java.nio.file.attribute.PosixFilePermissions.fromString;


/** Service to handle OMERO and IJ interactions **/
public class OMEROLoaderService extends IntegratedClient implements Serializable {
	
	
	/** Serial version UID. */
	private static final long serialVersionUID = 981655603055433265L;
	
	
	/** Default constructor. **/
	public OMEROLoaderService() {
		// Default constructor
	}
	
	
	/**
	 * Gets the selected image as an ImagePlus.
	 *
	 * @param imageIndex The index of the image to load.
	 *
	 * @return The selected image as an ImagePlus.
	 *
	 * @throws OMEROException Cannot connect to OMERO or access data.
	 */
	public ImagePlus getImage(int imageIndex)
	throws OMEROException {
		try {
			return getUserImage(imageIndex).toImagePlus(client);
		} catch (AccessException | ExecutionException | ServiceException e) {
			throw new OMEROException(e.getMessage(), e);
		}
	}
	
	
	/**
	 * Import the specified image into the selected dataset.
	 *
	 * @param image           The image to save.
	 * @param datasetOutIndex The index of the dataset to save the image into.
	 *
	 * @return The list of IDs of the imported images.
	 *
	 * @throws IOException    Cannot create temporary file for saving the image.
	 * @throws OMEROException Cannot connect to OMERO or access data.
	 */
	public List<Long> importImage(ImagePlus image, int datasetOutIndex)
	throws IOException, OMEROException {
		Path tmpDir;
		if (FileSystems.getDefault().supportedFileAttributeViews().contains("posix")) {
			FileAttribute<?> attr = asFileAttribute(fromString("rwx------"));
			tmpDir = createTempDirectory("omero_loader-plugin", attr);
		} else {
			tmpDir = createTempDirectory("omero_loader-plugin");
		}
		try {
			String title   = image.getTitle();
			String tmpPath = tmpDir + File.separator + title;
			
			DatasetWrapper dataset = getUserDataset(datasetOutIndex);
			return dataset.importImage(client, tmpPath);
		} catch (AccessException | ExecutionException | ServiceException | OMEROServerError e) {
			throw new OMEROException(e.getMessage(), e);
		} finally {
			Files.deleteIfExists(tmpDir);
		}
	}
	
	
	/**
	 * Gets the ROIs of the specified image.
	 *
	 * @param imageIndex The index of the image to load.
	 *
	 * @return The list of ROIs added to the specified image.
	 *
	 * @throws OMEROException Cannot connect to OMERO or access data.
	 */
	public List<Roi> getROIs(int imageIndex)
	throws OMEROException {
		try {
			return toImageJ(getUserImage(imageIndex).getROIs(client));
		} catch (ServiceException | AccessException | ExecutionException e) {
			throw new OMEROException(e.getMessage(), e);
		}
	}
	
	
	/**
	 * Saves the given ROIs to the specified image.
	 *
	 * @param rois       The list of ROIs to save.
	 * @param imageIndex The index of the image to save the ROIs to.
	 *
	 * @throws OMEROException Cannot connect to OMERO or access data.
	 */
	public void saveROIs(List<? extends Roi> rois, int imageIndex)
	throws OMEROException {
		try {
			getUserImage(imageIndex).saveROIs(client, fromImageJ(rois));
		} catch (ServiceException | AccessException | ExecutionException e) {
			throw new OMEROException(e.getMessage(), e);
		}
	}
	
	
	/**
	 * Deletes the ROIs of the specified image.
	 *
	 * @param imageIndex The index of the image to load.
	 *
	 * @throws InterruptedException The current thread was interrupted.
	 * @throws OMEROException       Cannot connect to OMERO or access data.
	 */
	public void deleteROIs(int imageIndex)
	throws InterruptedException, OMEROException {
		try {
			client.delete(getUserImage(imageIndex).getROIs(client));
		} catch (ServiceException | AccessException | ExecutionException | OMEROServerError e) {
			throw new OMEROException(e.getMessage(), e);
		}
	}
	
}
