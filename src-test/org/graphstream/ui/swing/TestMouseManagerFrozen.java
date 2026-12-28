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
package org.graphstream.ui.swing;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.awt.event.MouseEvent;

import org.graphstream.graph.Graph;
import org.graphstream.graph.implementations.SingleGraph;
import org.graphstream.ui.graphicGraph.GraphicElement;
import org.graphstream.ui.graphicGraph.GraphicGraph;
import org.graphstream.ui.swing_viewer.DefaultView;
import org.graphstream.ui.swing_viewer.SwingViewer;
import org.graphstream.ui.swing_viewer.util.DefaultMouseManager;
import org.graphstream.ui.view.Viewer;
import org.junit.Test;

/**
 * Dragging a node freezes it for the layout during the drag; releasing it must
 * not unfreeze a node that the user had frozen (gs-core#79).
 */
public class TestMouseManagerFrozen {

	/** Gives access to the press and release callbacks. */
	static class Manager extends DefaultMouseManager {
		void press(GraphicElement e, MouseEvent ev) {
			mouseButtonPressOnElement(e, ev);
		}

		void release(GraphicElement e, MouseEvent ev) {
			mouseButtonReleaseOffElement(e, ev);
		}
	}

	private Manager manager;
	private DefaultView view;
	private GraphicGraph gg;

	private void setUp() {
		System.setProperty("org.graphstream.ui", "swing");
		Graph g = new SingleGraph("g");
		g.addNode("free").setAttribute("xy", 0, 0);
		g.addNode("frozen").setAttribute("xy", 1, 1);
		g.getNode("frozen").setAttribute("layout.frozen");

		SwingViewer viewer = new SwingViewer(g, Viewer.ThreadingModel.GRAPH_IN_GUI_THREAD);
		view = (DefaultView) viewer.addDefaultView(false);
		gg = viewer.getGraphicGraph();
		manager = new Manager();
		manager.init(gg, view);
	}

	private MouseEvent event(int id) {
		return new MouseEvent(view, id, 0, 0, 10, 10, 1, false, MouseEvent.BUTTON1);
	}

	private void drag(GraphicElement e) {
		manager.press(e, event(MouseEvent.MOUSE_PRESSED));
		assertTrue("frozen during the drag", e.hasAttribute("layout.frozen"));
		manager.release(e, event(MouseEvent.MOUSE_RELEASED));
	}

	@Test
	public void testFrozenNodeStaysFrozen() {
		setUp();
		GraphicElement frozen = (GraphicElement) gg.getNode("frozen");
		drag(frozen);
		assertTrue(frozen.hasAttribute("layout.frozen"));
	}

	@Test
	public void testFreeNodeIsReleased() {
		setUp();
		GraphicElement free = (GraphicElement) gg.getNode("free");
		drag(free);
		assertFalse(free.hasAttribute("layout.frozen"));
	}

	/** A free node dragged after a frozen one is still released. */
	@Test
	public void testFrozenThenFree() {
		setUp();
		drag((GraphicElement) gg.getNode("frozen"));
		GraphicElement free = (GraphicElement) gg.getNode("free");
		drag(free);
		assertFalse(free.hasAttribute("layout.frozen"));
		assertTrue(gg.getNode("frozen").hasAttribute("layout.frozen"));
	}
}
