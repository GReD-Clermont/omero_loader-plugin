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

package fr.igred.ij.plugin.frame;

import fr.igred.ij.gui.OMEROLoaderConnectDialog;
import fr.igred.ij.omero.OMEROLoaderService;
import fr.igred.omero.Connector;
import fr.igred.omero.OMEROException;
import ij.IJ;
import ij.ImagePlus;
import ij.gui.Overlay;
import ij.gui.Roi;
import ij.plugin.frame.PlugInFrame;
import ij.plugin.frame.RoiManager;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.event.ActionListener;
import java.awt.event.ItemEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;

import static java.awt.Font.MONOSPACED;
import static java.awt.Font.PLAIN;
import static java.lang.Thread.currentThread;
import static javax.swing.JOptionPane.showMessageDialog;


/** Main class for the OMERO XTension. */
public final class OMEROLoaderPlugin extends PlugInFrame {
	
	/** Font for lists **/
	private static final Font LIST_FONT = new Font(MONOSPACED, PLAIN, 12);
	
	/** Warning message when no image is selected **/
	private static final String NO_IMAGE_SELECTED_WARN = "No image selected.";
	
	/** Connect button **/
	private final JButton connect    = new JButton("Connect");
	/** Disconnect button **/
	private final JButton disconnect = new JButton("Disconnect");
	
	/** Groups list **/
	private final JComboBox<String> groupList = new JComboBox<>();
	/** Users list **/
	private final JComboBox<String> userList  = new JComboBox<>();
	
	/** Projects list **/
	private final JComboBox<String> projectListIn = new JComboBox<>();
	/** Datasets list **/
	private final JComboBox<String> datasetListIn = new JComboBox<>();
	/** Images list **/
	private final JComboBox<String> imageListIn   = new JComboBox<>();
	
	/** ROIs mode list **/
	private final JComboBox<ROIMode> roiMode = new JComboBox<>(ROIMode.values());
	
	/** Underlying OMERO client handler **/
	private final OMEROLoaderService loader = new OMEROLoaderService();
	
	
	/**
	 * Creates a new window.
	 */
	public OMEROLoaderPlugin() {
		super("OMERO Data Loader");
		
		final int width  = 800;
		final int height = 260;
		
		super.setSize(width, height);
		super.setMinimumSize(super.getSize());
		super.setLocationRelativeTo(null);
		super.addWindowListener(new ClientDisconnector());
		
		JPanel mainPanel = new JPanel();
		mainPanel.setLayout(new BoxLayout(mainPanel, BoxLayout.PAGE_AXIS));
		super.add(mainPanel);
		
		JPanel roiPanel = new JPanel();
		roiPanel.add(roiMode);
		roiPanel.setBorder(BorderFactory.createTitledBorder("ROI management"));
		
		JPanel connection = createConnectionPanel();
		
		JPanel context = createContextPanel();
		
		JPanel header = new JPanel();
		header.setLayout(new BoxLayout(header, BoxLayout.LINE_AXIS));
		header.add(roiPanel);
		header.add(connection);
		header.add(context);
		mainPanel.add(header);
		
		JPanel input = createInputPanel();
		mainPanel.add(input);
		
		repack();
		
		roiPanel.setMaximumSize(roiPanel.getSize());
		connection.setMaximumSize(connection.getSize());
		
		Dimension contextSize = context.getMaximumSize();
		contextSize.height = context.getSize().height;
		context.setMaximumSize(contextSize);
		
		Dimension inputSize = input.getMaximumSize();
		inputSize.height = input.getSize().height;
		input.setMaximumSize(inputSize);
	}
	
	
	/**
	 * Creates an horizontal rigid area of fixed size.
	 *
	 * @return The horizontal rigid area.
	 */
	private static Component createHorizontalRigidArea() {
		return Box.createRigidArea(new Dimension(10, 0));
	}
	
	
	/**
	 * Adds items from a {@code List<String>} to a {@code JComboBox<String>}.
	 *
	 * @param objNames The names.
	 * @param box      The JComboBox to populate.
	 */
	private static void updateBox(Iterable<String> objNames,
	                              JComboBox<? super String> box,
	                              int defaultIndex) {
		// Preserve action listeners
		ActionListener[] actionListeners = box.getActionListeners();
		
		// Remove them temporarily
		for (ActionListener listener : actionListeners) {
			box.removeActionListener(listener);
		}
		
		// Populate the list
		box.removeAllItems();
		for (String objName : objNames) {
			box.addItem(objName);
		}
		
		// Re-add action listeners
		for (ActionListener listener : actionListeners) {
			box.addActionListener(listener);
		}
		
		// Select the default index if possible
		if (box.getItemCount() > 0) {
			box.setSelectedIndex(defaultIndex);
		}
	}
	
	
	/**
	 * Shows a warning window.
	 *
	 * @param message The warning message.
	 */
	public static void warningWindow(String message) {
		showMessageDialog(null, message, "Warning", JOptionPane.WARNING_MESSAGE);
	}
	
	
	/**
	 * Shows an error window.
	 *
	 * @param message The error message.
	 */
	public static void errorWindow(String message) {
		showMessageDialog(null, message, "Error", JOptionPane.ERROR_MESSAGE);
	}
	
	
	/**
	 * Gets the RoiManager.
	 *
	 * @return The RoiManager.
	 */
	private static RoiManager getRoiManager() {
		RoiManager rm = RoiManager.getInstance();
		if (rm == null) {
			rm = new RoiManager();
		}
		return rm;
	}
	
	
	/**
	 * Gets the overlay of an ImagePlus.
	 *
	 * @param imp The ImagePlus.
	 *
	 * @return The overlay.
	 */
	private static Overlay getOverlay(ImagePlus imp) {
		if (imp == null || imp.getOverlay() == null) {
			return new Overlay();
		} else {
			return imp.getOverlay();
		}
	}
	
	
	/**
	 * Creates the connection panel.
	 *
	 * @return The connection panel.
	 */
	private JPanel createConnectionPanel() {
		JPanel connection       = new JPanel();
		JLabel labelConnection  = new JLabel("Status: ");
		JLabel connectionStatus = new JLabel("Disconnected");
		labelConnection.setLabelFor(connectionStatus);
		connectionStatus.setForeground(Color.RED);
		connection.add(labelConnection);
		connection.add(connectionStatus);
		connection.add(createHorizontalRigidArea());
		connection.add(connect);
		connection.add(disconnect);
		disconnect.setVisible(false);
		connect.addActionListener(e -> connect(connectionStatus));
		disconnect.addActionListener(e -> disconnect(connectionStatus));
		connection.setBorder(BorderFactory.createTitledBorder("Connection"));
		return connection;
	}
	
	
	/**
	 * Creates the context panel.
	 *
	 * @return The context panel.
	 */
	private JPanel createContextPanel() {
		JLabel labelGroup = new JLabel("Group: ");
		JLabel labelUser  = new JLabel("User: ");
		labelGroup.setLabelFor(groupList);
		labelUser.setLabelFor(userList);
		
		JPanel context = new JPanel();
		context.add(labelGroup);
		context.add(groupList);
		context.add(createHorizontalRigidArea());
		context.add(labelUser);
		context.add(userList);
		context.setBorder(BorderFactory.createTitledBorder("Group & User"));
		
		groupList.addItemListener(this::updateGroup);
		userList.addItemListener(this::updateUser);
		groupList.setFont(LIST_FONT);
		userList.setFont(LIST_FONT);
		
		return context;
	}
	
	
	/**
	 * Creates the containers panel.
	 *
	 * @return The containers panel.
	 */
	private JPanel createContainersPanel() {
		JLabel labelProjectIn = new JLabel("Project: ");
		JLabel labelDatasetIn = new JLabel("Dataset: ");
		labelProjectIn.setLabelFor(projectListIn);
		labelDatasetIn.setLabelFor(datasetListIn);
		
		JPanel containers = new JPanel();
		containers.add(labelProjectIn);
		containers.add(projectListIn);
		containers.add(createHorizontalRigidArea());
		containers.add(labelDatasetIn);
		containers.add(datasetListIn);
		return containers;
	}
	
	
	/**
	 * Creates the images panel.
	 *
	 * @return The images panel.
	 */
	private JPanel createImagesPanel() {
		JLabel labelImageIn = new JLabel("Image: ");
		labelImageIn.setLabelFor(imageListIn);
		JPanel images = new JPanel();
		images.add(labelImageIn);
		images.add(imageListIn);
		return images;
	}
	
	
	/**
	 * Creates the input panel.
	 *
	 * @return The input panel.
	 */
	private JPanel createInputPanel() {
		JPanel input = new JPanel();
		input.add(createContainersPanel());
		input.add(createImagesPanel());
		input.add(createInputActionsPanel());
		input.setLayout(new BoxLayout(input, BoxLayout.PAGE_AXIS));
		input.setBorder(BorderFactory.createTitledBorder("Input"));
		projectListIn.addItemListener(this::updateInputProject);
		datasetListIn.addItemListener(this::updateInputDataset);
		imageListIn.addItemListener(e -> repack());
		projectListIn.setFont(LIST_FONT);
		datasetListIn.setFont(LIST_FONT);
		imageListIn.setFont(LIST_FONT);
		return input;
	}
	
	
	/**
	 * Creates the input actions panel containing the action buttons for input.
	 *
	 * @return The actions panel.
	 */
	private JPanel createInputActionsPanel() {
		JPanel  actions    = new JPanel();
		JButton loadImage  = new JButton("Load Image");
		JButton loadROIs   = new JButton("Load ROIs");
		JButton saveROIs   = new JButton("Save ROIs");
		JButton deleteROIs = new JButton("Delete all ROIs");
		loadImage.addActionListener(e -> loadImage());
		loadROIs.addActionListener(e -> loadROIs());
		saveROIs.addActionListener(e -> saveROIs());
		deleteROIs.addActionListener(e -> deleteROIs());
		actions.add(loadImage);
		actions.add(createHorizontalRigidArea());
		actions.add(loadROIs);
		actions.add(createHorizontalRigidArea());
		actions.add(saveROIs);
		actions.add(createHorizontalRigidArea());
		actions.add(deleteROIs);
		actions.setLayout(new BoxLayout(actions, BoxLayout.LINE_AXIS));
		return actions;
	}
	
	
	/**
	 * Updates the display when the input dataset is changed.
	 *
	 * @param e The event triggering this.
	 */
	private void updateInputDataset(ItemEvent e) {
		if (e.getStateChange() == ItemEvent.SELECTED) {
			Object source = e.getSource();
			if (source instanceof JComboBox<?>) {
				JComboBox<?> box = (JComboBox<?>) source;
				
				int datasetIndex = box.getSelectedIndex();
				try {
					loader.loadUserImages(datasetIndex);
				} catch (OMEROException ex) {
					errorWindow(ex.getMessage());
				}
				
				imageListIn.removeAllItems();
				updateBox(loader.getUserImageNames(), imageListIn, 0);
			}
		}
		this.repack();
	}
	
	
	/**
	 * Updates the display when the input project is changed.
	 *
	 * @param e The event triggering this.
	 */
	private void updateInputProject(ItemEvent e) {
		if (e.getStateChange() == ItemEvent.SELECTED) {
			Object source = e.getSource();
			if (source instanceof JComboBox<?>) {
				int projectIndex = ((JComboBox<?>) source).getSelectedIndex();
				
				try {
					loader.loadUserDatasets(projectIndex);
				} catch (OMEROException ex) {
					errorWindow(ex.getMessage());
				}
				
				imageListIn.removeAllItems();
				datasetListIn.removeAllItems();
				updateBox(loader.getUserDatasetNames(), datasetListIn, 0);
			}
		}
	}
	
	
	/**
	 * Updates the display when the selected user is changed.
	 *
	 * @param e The event triggering this.
	 */
	private void updateUser(ItemEvent e) {
		if (e.getStateChange() == ItemEvent.SELECTED) {
			int userIndex = userList.getSelectedIndex() - 1;
			
			loader.loadUserProjects(userIndex);
			
			imageListIn.removeAllItems();
			datasetListIn.removeAllItems();
			updateBox(loader.getUserProjectNames(), projectListIn, 0);
			projectListIn.addItem("[Orphaned datasets]");
		}
	}
	
	
	/**
	 * Updates the display when the selected group is changed.
	 *
	 * @param e The event triggering this.
	 */
	private void updateGroup(ItemEvent e) {
		if (e.getStateChange() == ItemEvent.SELECTED) {
			int groupIndex = groupList.getSelectedIndex();
			
			try {
				loader.switchGroup(groupIndex);
			} catch (OMEROException ex) {
				errorWindow(ex.getMessage());
			}
			
			updateBox(loader.getUserNames(), userList, -1);
			
			// Add "All members" option
			userList.insertItemAt("All members", 0);
			// Select current user (+1 because of "All members" option)
			int userIndex = loader.getUserIndex(loader.getUser().getId());
			userList.setSelectedIndex(userIndex + 1);
		}
	}
	
	
	/**
	 * Displays a connection dialogue to connect to OMERO.
	 */
	private void connect(JLabel connectionStatus) {
		Color green = new Color(0, 153, 0);
		
		boolean connected = false;
		
		Connector connectDialog = new OMEROLoaderConnectDialog();
		try {
			connected = loader.connect(connectDialog);
		} catch (OMEROException ex) {
			errorWindow(ex.getMessage());
		}
		if (connected) {
			int groupIndex = loader.getGroupIndex(loader.getCurrentGroupId());
			
			updateBox(loader.getGroupNames(), groupList, groupIndex);
			
			connectionStatus.setText("Connected");
			connectionStatus.setForeground(green);
			connect.setVisible(false);
			disconnect.setVisible(true);
		}
	}
	
	
	/**
	 * Disconnects from OMERO.
	 */
	private void disconnect(JLabel connectionStatus) {
		loader.disconnect();
		connectionStatus.setText("Disconnected");
		connectionStatus.setForeground(Color.RED);
		connect.setVisible(true);
		disconnect.setVisible(false);
		groupList.removeAllItems();
		userList.removeAllItems();
		projectListIn.removeAllItems();
		datasetListIn.removeAllItems();
		imageListIn.removeAllItems();
	}
	
	
	/**
	 * Cleans up resources.
	 */
	private void cleanUp() {
		disconnect.doClick();
		loader.cleanUp();
	}
	
	
	/**
	 * Releases all of the native screen resources used by this {@code Window}, its subcomponents, and all of its owned
	 * children. That is, the resources for these {@code Component}s will be destroyed, any memory they consume will be
	 * returned to the OS, and they will be marked as undisplayable.
	 * <p>
	 * The {@code Window} and its subcomponents can be made displayable again by rebuilding the native resources with a
	 * subsequent call to {@code pack} or {@code show}. The states of the recreated {@code Window} and its subcomponents
	 * will be identical to the states of these objects at the point where the {@code Window} was disposed (not
	 * accounting for additional modifications between those actions).
	 * <p>
	 * <b>Note</b>: When the last displayable window
	 * within the Java virtual machine (VM) is disposed of, the VM may terminate.  See <a
	 * href="doc-files/AWTThreadIssues.html#Autoshutdown"> AWT Threading Issues</a> for more information.
	 *
	 * @see Component#isDisplayable
	 * @see #pack
	 * @see #show
	 */
	@Override
	public void dispose() {
		cleanUp();
		super.dispose();
	}
	
	
	/**
	 * Loads the selected image into ImageJ.
	 */
	private void loadImage() {
		int imageIndex = imageListIn.getSelectedIndex();
		
		if (imageIndex >= 0) {
			try {
				loader.getImage(imageIndex).show();
			} catch (OMEROException e) {
				errorWindow(e.getMessage());
			}
		} else {
			warningWindow(NO_IMAGE_SELECTED_WARN);
		}
	}
	
	
	/**
	 * Loads the Surfaces ROIs from the selected image.
	 */
	private void loadROIs() {
		int imageIndex = imageListIn.getSelectedIndex();
		
		ROIMode mode = roiMode.getItemAt(roiMode.getSelectedIndex());
		
		if (imageIndex >= 0) {
			try {
				Collection<Roi> ijRois = loader.getROIs(imageIndex);
				if (mode == ROIMode.ROI_MANAGER) {
					RoiManager rm = getRoiManager();
					ijRois.forEach(rm::addRoi);
				} else if (mode == ROIMode.OVERLAY) {
					ImagePlus imp = IJ.getImage();
					
					Overlay overlay = getOverlay(imp);
					ijRois.forEach(overlay::add);
					if (imp != null) {
						imp.setOverlay(overlay);
					}
				}
			} catch (OMEROException e) {
				errorWindow(e.getMessage());
			}
		} else {
			warningWindow(NO_IMAGE_SELECTED_WARN);
		}
	}
	
	
	/**
	 * Saves the ROIs from the current ImagePlus to the selected image on OMERO.
	 */
	private void saveROIs() {
		int imageIndex = imageListIn.getSelectedIndex();
		
		ROIMode mode = roiMode.getItemAt(roiMode.getSelectedIndex());
		
		if (imageIndex >= 0) {
			List<Roi> ijRois;
			if (mode == ROIMode.ROI_MANAGER) {
				RoiManager rm = getRoiManager();
				ijRois = Arrays.asList(rm.getRoisAsArray());
			} else if (mode == ROIMode.OVERLAY) {
				ImagePlus imp     = IJ.getImage();
				Overlay   overlay = getOverlay(imp);
				ijRois = Arrays.asList(overlay.toArray());
			} else {
				ijRois = List.of();
			}
			try {
				loader.saveROIs(ijRois, imageIndex);
			} catch (OMEROException e) {
				errorWindow(e.getMessage());
			}
		} else {
			warningWindow(NO_IMAGE_SELECTED_WARN);
		}
	}
	
	
	/**
	 * Deletes the ROIs from the selected image.
	 */
	private void deleteROIs() {
		int imageIndex = imageListIn.getSelectedIndex();
		
		if (imageIndex >= 0) {
			String msg = "Delete all ROIs from the selected image on OMERO?";
			int choice = JOptionPane.showConfirmDialog(this,
													   msg,
													   "Confirm deletion",
													   JOptionPane.YES_NO_OPTION,
													   JOptionPane.WARNING_MESSAGE);
			if (choice == JOptionPane.YES_OPTION) {
				try {
					loader.deleteROIs(imageIndex);
				} catch (OMEROException e) {
					errorWindow(e.getMessage());
				} catch (InterruptedException e) {
					IJ.error("Thread interrupted while deleting ROIs: " + e.getMessage());
					currentThread().interrupt();
				}
			}
		} else {
			warningWindow(NO_IMAGE_SELECTED_WARN);
		}
	}
	
	
	/**
	 * Repacks this window.
	 */
	private void repack() {
		this.pack();
		this.setMinimumSize(this.getSize());
	}
	
	
	/**
	 * Starts the plugin and displays the window.
	 *
	 * @param arg The arguments.
	 */
	@Override
	public void run(String arg) {
		this.setVisible(true);
	}
	
	
	/** ROIs mode enum **/
	private enum ROIMode {
		ROI_MANAGER("ROI Manager"),
		OVERLAY("Overlay");
		
		/** Label of the ROIMode **/
		private final String label;
		
		
		/**
		 * Constructor for ROIMode.
		 *
		 * @param label The label of the ROIMode.
		 */
		ROIMode(String label) {
			this.label = label;
		}
		
		
		@Override
		public String toString() {
			return label;
		}
	}
	
	/**
	 * Window adapter to clean up and dispose of the current object when closing.
	 */
	private class ClientDisconnector extends WindowAdapter {
		
		/** Constructor **/
		ClientDisconnector() {
		}
		
		
		/**
		 * Invoked when a window is in the process of being closed.
		 *
		 * @param e the event to be processed
		 */
		@Override
		public void windowClosing(WindowEvent e) {
			dispose();
		}
		
	}
	
	
}
