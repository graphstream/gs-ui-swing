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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.EnumSet;

import org.graphstream.ui.geom.Point3;
import org.graphstream.ui.graphicGraph.GraphicElement;
import org.graphstream.ui.graphicGraph.GraphicGraph;
import org.graphstream.ui.view.util.InteractiveElement;
import org.junit.Before;
import org.junit.Test;

/**
 * Rendering into a Graphics2D that already has a transform, as Swing gives one
 * on a high density screen (scale 2) for a component that is not at the origin
 * of the window (issues graphstream/gs-core#301, #80, #360, gs-ui-swing#15).
 * Pixel coordinates of the camera are those of the mouse: logical pixels
 * relative to the component.
 */
public class TestHiDpi {

	private static final int W = 300, H = 200; // component size, logical pixels
	private static final int OX = 60, OY = 40; // component origin, device pixels
	private static final double SCALE = 2;

	private GraphicGraph graph;
	private SwingGraphRenderer renderer;
	private BufferedImage image;

	@Before
	public void setUp() {
		graph = new GraphicGraph("g");
		graph.setAttribute("ui.stylesheet",
				"graph { fill-color: white; } node { size: 20px; fill-color: red; } edge { fill-color: white; }");
		graph.addNode("A").setAttribute("xy", 0, 0);
		graph.addNode("B").setAttribute("xy", 3, 2);
		graph.addNode("C").setAttribute("xy", 3, 0);

		renderer = new SwingGraphRenderer();
		renderer.open(graph, null);

		image = new BufferedImage((int) (OX + SCALE * W), (int) (OY + SCALE * H), BufferedImage.TYPE_INT_RGB);
		Graphics2D g = image.createGraphics();
		g.setColor(Color.WHITE);
		g.fillRect(0, 0, image.getWidth(), image.getHeight());
		g.translate(OX, OY);
		g.scale(SCALE, SCALE);
		renderer.render(g, 0, 0, W, H);
		g.dispose();
	}

	private Point3 px(String node) {
		GraphicElement n = (GraphicElement) graph.getNode(node);
		return renderer.getCamera().transformGuToPx(n.getX(), n.getY(), 0);
	}

	private boolean isRed(double logicalX, double logicalY) {
		int rgb = image.getRGB((int) Math.round(OX + SCALE * logicalX), (int) Math.round(OY + SCALE * logicalY));
		Color c = new Color(rgb);
		return c.getRed() > 200 && c.getGreen() < 80 && c.getBlue() < 80;
	}

	/** Camera pixel positions are logical pixels inside the component. */
	@Test
	public void testPixelPositionsAreLogical() {
		for (String id : new String[] { "A", "B", "C" }) {
			Point3 p = px(id);
			assertTrue(id + " x=" + p.x, p.x >= 0 && p.x <= W);
			assertTrue(id + " y=" + p.y, p.y >= 0 && p.y <= H);
			assertTrue("node " + id + " is drawn where the camera says", isRed(p.x, p.y));
		}
	}

	/**
	 * Clicking where a node is visible finds it: the nodes are located in the
	 * image, and their position converted to logical pixels in the component, as
	 * a mouse event gives it.
	 */
	@Test
	public void testFindNodeWhereItIsDrawn() {
		java.util.List<double[]> blobs = redBlobCenters();
		assertEquals("3 nodes drawn", 3, blobs.size());

		java.util.Set<String> found = new java.util.HashSet<>();
		for (double[] c : blobs) {
			double mouseX = (c[0] - OX) / SCALE;
			double mouseY = (c[1] - OY) / SCALE;
			GraphicElement e = renderer.findGraphicElementAt(EnumSet.of(InteractiveElement.NODE), mouseX, mouseY);
			assertNotNull("no node found at the mouse position " + mouseX + "," + mouseY, e);
			found.add(e.getId());
		}
		assertEquals(3, found.size());
	}

	/** Centers (device pixels) of the groups of red pixels. */
	private java.util.List<double[]> redBlobCenters() {
		java.util.List<double[]> sums = new java.util.ArrayList<>(); // x, y, count
		for (int y = 0; y < image.getHeight(); y++)
			for (int x = 0; x < image.getWidth(); x++) {
				Color c = new Color(image.getRGB(x, y));
				if (c.getRed() > 200 && c.getGreen() < 80 && c.getBlue() < 80) {
					double[] blob = null;
					for (double[] b : sums)
						if (Math.abs(b[0] / b[2] - x) < 40 && Math.abs(b[1] / b[2] - y) < 40)
							blob = b;
					if (blob == null)
						sums.add(blob = new double[3]);
					blob[0] += x;
					blob[1] += y;
					blob[2]++;
				}
			}
		java.util.List<double[]> centers = new java.util.ArrayList<>();
		for (double[] b : sums)
			centers.add(new double[] { b[0] / b[2], b[1] / b[2] });
		return centers;
	}

	/** Going from pixels back to graph units gives the node position. */
	@Test
	public void testPixelsToGraphUnits() {
		Point3 p = px("B");
		Point3 gu = renderer.getCamera().transformPxToGu(p.x, p.y);
		assertEquals(3, gu.x, 1e-6);
		assertEquals(2, gu.y, 1e-6);
	}
}
