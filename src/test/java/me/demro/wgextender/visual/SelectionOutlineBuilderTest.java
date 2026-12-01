package me.demro.wgextender.visual;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SelectionOutlineBuilderTest {

    @Test
    void singleBlockHasOuterOneByOneBox() {
        SelectionOutlineBuilder.Outline outline =
                SelectionOutlineBuilder.build(5, 64, -3, 5, 64, -3, 1.0D, 512);

        assertEquals(1, outline.width());
        assertEquals(1, outline.height());
        assertEquals(1, outline.length());
        assertEquals(1L, outline.volume());
        assertEquals(8, outline.points().size());
        assertTrue(outline.points().contains(new SelectionOutlineBuilder.Point(5, 64, -3)));
        assertTrue(outline.points().contains(new SelectionOutlineBuilder.Point(6, 65, -2)));
    }

    @Test
    void dimensionsAndVolumeAreInclusive() {
        SelectionOutlineBuilder.Outline outline =
                SelectionOutlineBuilder.build(0, 0, 0, 9, 4, 2, 1.0D, 512);

        assertEquals(10, outline.width());
        assertEquals(5, outline.height());
        assertEquals(3, outline.length());
        assertEquals(150L, outline.volume());
        assertTrue(outline.points().size() > 8);
    }

    @Test
    void largeSelectionRespectsParticleBudget() {
        SelectionOutlineBuilder.Outline outline =
                SelectionOutlineBuilder.build(-1000, -2000, -3000, 1000, 2000, 3000, 1.0D, 256);

        assertTrue(outline.points().size() <= 256);
        assertTrue(outline.points().size() >= 8);
    }

    @Test
    void thinLongSelectionRespectsBudget() {
        SelectionOutlineBuilder.Outline outline =
                SelectionOutlineBuilder.build(0, 0, 0, 100_000, 0, 0, 0.25D, 128);

        assertTrue(outline.points().size() <= 128);
        assertEquals(100_001, outline.width());
        assertEquals(1, outline.height());
        assertEquals(1, outline.length());
    }

    @Test
    void allPointsLieOnCuboidEdges() {
        SelectionOutlineBuilder.Outline outline =
                SelectionOutlineBuilder.build(10, 20, 30, 20, 30, 40, 2.0D, 512);
        List<SelectionOutlineBuilder.Point> points = outline.points();

        for (SelectionOutlineBuilder.Point point : points) {
            int coordinateOnBoundary = 0;
            if (point.x() == 10.0D || point.x() == 21.0D) {
                coordinateOnBoundary++;
            }
            if (point.y() == 20.0D || point.y() == 31.0D) {
                coordinateOnBoundary++;
            }
            if (point.z() == 30.0D || point.z() == 41.0D) {
                coordinateOnBoundary++;
            }
            assertTrue(coordinateOnBoundary >= 2,
                    "Point is not on an edge: " + point);
        }
    }
}
