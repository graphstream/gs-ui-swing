/*
 * This file is part of GraphStream <http://graphstream-project.org>.
 * 
 * GraphStream is a library whose purpose is to handle static or dynamic
 * graph, create them from scratch, file or any source and display them.
 * 
 * This program is free software distributed under the terms of two licenses, the
 * CeCILL-C license that fits European law, and the GNU Lesser General Public
 * License. You can  use, modify and/ or redistribute the software under the terms
 * of the CeCILL-C license as circulated by CEA, CNRS and INRIA at the following
 * URL <http://www.cecill.info> or under the terms of the GNU LGPL as published by
 * the Free Software Foundation, either version 3 of the License, or (at your
 * option) any later version.
 * 
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY
 * WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A
 * PARTICULAR PURPOSE.  See the GNU Lesser General Public License for more details.
 * 
 * You should have received a copy of the GNU Lesser General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 * 
 * The fact that you are presently reading this means that you have had
 * knowledge of the CeCILL-C and LGPL licenses and that you accept their terms.
 */
package org.graphstream.ui.swing_viewer;

import static org.junit.Assert.assertEquals;
import static org.junit.Assume.assumeFalse;

import java.awt.GraphicsEnvironment;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.util.concurrent.atomic.AtomicInteger;

import javax.swing.JFrame;
import javax.swing.SwingUtilities;

import org.graphstream.graph.Graph;
import org.graphstream.graph.implementations.SingleGraph;
import org.graphstream.ui.graphicGraph.GraphicGraph;
import org.graphstream.ui.view.View;
import org.graphstream.ui.view.Viewer;
import org.graphstream.ui.view.util.ShortcutManager;
import org.junit.Test;

/**
 * A shortcut manager that does not extend DefaultShortcutManager can be used,
 * and gets the keys typed in the frame of the view (issue
 * graphstream/gs-core#326).
 */
public class TestShortcutManager {

	/** A shortcut manager that only counts the keys pressed. */
	static class CountingShortcutManager extends KeyAdapter implements ShortcutManager {
		final AtomicInteger pressed = new AtomicInteger();
		View view;

		@Override
		public void init(GraphicGraph graph, View view) {
			this.view = view;
			view.addListener("Key", this);
		}

		@Override
		public void release() {
			view.removeListener("Key", this);
		}

		@Override
		public void keyPressed(KeyEvent e) {
			pressed.incrementAndGet();
		}
	}

	static {
		System.setProperty("org.graphstream.ui", "swing");
	}

	private static SwingViewer viewer() {
		Graph g = new SingleGraph("g");
		g.addNode("A").setAttribute("xy", 0, 0);
		return new SwingViewer(g, Viewer.ThreadingModel.GRAPH_IN_GUI_THREAD);
	}

	private static KeyEvent key(java.awt.Component source) {
		return new KeyEvent(source, KeyEvent.KEY_PRESSED, System.currentTimeMillis(), 0, KeyEvent.VK_A, 'a');
	}

	/** Without a frame: the keys forwarded by the frame reach the custom manager. */
	@Test
	public void frameKeysReachACustomManager() {
		DefaultView view = (DefaultView) viewer().addDefaultView(false);
		CountingShortcutManager custom = new CountingShortcutManager();
		view.setShortcutManager(custom);

		view.frameKeyForwarder.keyPressed(key(view));

		assertEquals(1, custom.pressed.get());
	}

	/** A custom manager set before the frame is opened (ClassCastException before). */
	@Test
	public void customManagerThenFrame() throws Exception {
		assumeFalse(GraphicsEnvironment.isHeadless());
		DefaultView view = (DefaultView) viewer().addDefaultView(false);
		CountingShortcutManager custom = new CountingShortcutManager();
		view.setShortcutManager(custom);

		SwingUtilities.invokeAndWait(() -> view.openInAFrame(true));
		JFrame frame = (JFrame) SwingUtilities.getWindowAncestor(view);
		SwingUtilities.invokeAndWait(() -> frame.dispatchEvent(key(frame)));
		SwingUtilities.invokeAndWait(() -> view.openInAFrame(false));

		assertEquals(1, custom.pressed.get());
	}

	/**
	 * A custom manager set after the frame is opened gets the keys of the frame,
	 * and closing the frame works (ClassCastException before).
	 */
	@Test
	public void frameThenCustomManager() throws Exception {
		assumeFalse(GraphicsEnvironment.isHeadless());
		SwingViewer viewer = viewer();
		DefaultView view = (DefaultView) viewer.addDefaultView(true);
		CountingShortcutManager custom = new CountingShortcutManager();
		SwingUtilities.invokeAndWait(() -> view.setShortcutManager(custom));

		JFrame frame = (JFrame) SwingUtilities.getWindowAncestor(view);
		SwingUtilities.invokeAndWait(() -> frame.dispatchEvent(key(frame)));
		SwingUtilities.invokeAndWait(() -> view.openInAFrame(false));

		assertEquals(1, custom.pressed.get());
	}
}
