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
package org.graphstream.ui.swing.renderer.shape.swing;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.font.TextLayout;
import java.awt.image.BufferedImage;

import org.graphstream.ui.graphicGraph.GraphicGraph;
import org.graphstream.ui.graphicGraph.GraphicNode;
import org.graphstream.ui.swing.BackendJ2D;
import org.graphstream.ui.view.camera.DefaultCamera2D;
import org.junit.Test;

/**
 * Labels containing "\n" are drawn on several lines. The last line stays where a
 * single line label is drawn and the previous lines are stacked above it.
 */
public class TestMultilineLabels {

	private static final double EPS = 1e-9;

	private IconAndText labelFor(String label) {
		GraphicGraph graph = new GraphicGraph("g");
		graph.setAttribute("ui.stylesheet", "node { text-size: 14px; }");
		GraphicNode node = (GraphicNode) graph.addNode("A");
		IconAndText iat = IconAndText.apply(node.getStyle(), new DefaultCamera2D(graph), node);
		iat.setText(null, label);
		return iat;
	}

	private SwingTextBox boxFor(String label) {
		return (SwingTextBox) labelFor(label).text;
	}

	private TextLayout layout(SwingTextBox box, String line) {
		return new TextLayout(line, box.font, TextBox.defaultFontRenderContext);
	}

	private double lineHeight(TextLayout l) {
		return l.getAscent() + l.getDescent() + l.getLeading();
	}

	@Test
	public void testSingleLineIsUnchanged() {
		SwingTextBox box = boxFor("Hello");
		TextLayout ref = layout(box, "Hello");
		assertEquals(1, box.getLineCount());
		assertEquals(ref.getAscent(), box.getAscent(), EPS);
		assertEquals(ref.getDescent(), box.getDescent(), EPS);
		assertEquals(ref.getBounds().getWidth(), box.getWidth(), EPS);
		assertEquals(ref.getBounds().getHeight(), box.getHeight(), EPS);
	}

	@Test
	public void testTwoLines() {
		SwingTextBox box = boxFor("A\nA much wider line");
		TextLayout a = layout(box, "A");
		TextLayout wide = layout(box, "A much wider line");

		assertEquals("A\nA much wider line", box.getText());
		assertEquals(2, box.getLineCount());
		assertEquals(a.getAscent() + lineHeight(a), box.getAscent(), EPS);
		assertEquals(a.getDescent(), box.getDescent(), EPS);
		assertEquals(wide.getBounds().getWidth(), box.getWidth(), EPS);
	}

	@Test
	public void testLabelHeightGrowsByOneLinePerLine() {
		SwingTextBox one = boxFor("A");
		double h1 = labelFor("A").getHeight();
		double h3 = labelFor("A\nB\nC").getHeight();
		assertEquals(2 * lineHeight(layout(one, "A")), h3 - h1, EPS);
	}

	@Test
	public void testEmptyLinesAreKept() {
		SwingTextBox box = boxFor("A\n\nB");
		assertEquals(3, box.getLineCount());
		assertEquals(box.text.getAscent() + 2 * lineHeight(box.text), box.getAscent(), EPS);
	}

	@Test
	public void testWindowsLineBreaksAndTrailingBreak() {
		assertEquals(2, boxFor("A\r\nB").getLineCount());
		assertEquals(1, boxFor("A\n").getLineCount());
	}

	@Test
	public void testOnlyLineBreaks() {
		SwingTextBox box = boxFor("\n\n");
		assertNull(box.text);
		assertEquals(0, box.getWidth(), EPS);
		assertEquals(0, box.getAscent(), EPS);
		render("\n\n"); // must not throw
	}

	/** The last line is drawn where the single line was, the first one above it. */
	@Test
	public void testRendering() {
		Rectangle one = inkBounds(render("X"));
		Rectangle two = inkBounds(render("X\nX"));
		double lh = lineHeight(boxFor("X").text);

		assertEquals(one.x, two.x);
		assertEquals(one.width, two.width);
		assertEquals(one.y + one.height, two.y + two.height);
		assertEquals(one.y - lh, two.y, 1.0);
		assertTrue(two.height > one.height);
	}

	private BufferedImage render(String label) {
		BufferedImage img = new BufferedImage(200, 200, BufferedImage.TYPE_INT_RGB);
		Graphics2D g = img.createGraphics();
		g.setColor(Color.WHITE);
		g.fillRect(0, 0, 200, 200);
		BackendJ2D backend = new BackendJ2D();
		backend.prepareNewFrame(g);
		boxFor(label).render(backend, 50, 150);
		g.dispose();
		return img;
	}

	private static Rectangle inkBounds(BufferedImage img) {
		Rectangle r = null;
		for (int y = 0; y < img.getHeight(); y++)
			for (int x = 0; x < img.getWidth(); x++)
				if ((img.getRGB(x, y) & 0xFFFFFF) != 0xFFFFFF) {
					if (r == null)
						r = new Rectangle(x, y, 1, 1);
					else
						r.add(new Rectangle(x, y, 1, 1));
				}
		return r;
	}
}
