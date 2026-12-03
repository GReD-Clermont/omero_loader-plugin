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


import fr.igred.omero.ij.loader.OMEROLoaderPlugin;
import ij.IJ;


/** Test class to launch OMEROLoaderPlugin from tests. */
public final class OMEROLoaderTest {


	/** Private constructor to prevent instantiation. */
	private OMEROLoaderTest() {
	}


	/** Main method to launch OMEROLoaderPlugin. */
	public static void main(String[] args) {
		Class<?> clazz = OMEROLoaderPlugin.class;
		String name = clazz.getName();
		String url = clazz.getResource("/" +
		                               name.replace('.', '/') +
		                               ".class").toString();
		String pluginsDir = url.substring(5, url.length() - name.length() - 6);
		System.setProperty("plugins.dir", pluginsDir);
		// run the plugin
		IJ.runPlugIn(name, "");
	}

}