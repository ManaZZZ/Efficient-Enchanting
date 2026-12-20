package efficient.enchanting.client.planner;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PlanLayoutTest {
    @Test void currentStepStaysInView() {
        for (int count = 1; count <= 12; count++) for (int visible = 1; visible <= count; visible++) for (int current = 1; current <= count; current++) {
            int start = PlanHud.windowStart(count, visible, current);
            String sample = count + " steps, " + visible + " visible, step " + current;
            assertTrue(start >= 0 && start + visible <= count, sample);
            assertTrue(current - 1 >= start && current - 1 < start + visible, sample);
        }
    }
    /** Every GUI width from the vanilla minimum up, with a 176-pixel container in the middle and beside an open recipe book. */
    @Test void panelsStayOnScreenAndOffTheContainer() {
        for (int screen = 320; screen <= 1000; screen++) for (int shift : new int[] {0, 77}) {
            int left = (screen - 176) / 2 + shift, right = left + 176;
            if (right > screen) continue;
            var place = SelectionController.Placement.beside(screen, left, 176);
            assertNotNull(place);
            int end = place.x() + (int) Math.floor(place.width() * place.scale());
            String sample = screen + " wide, container at " + left + ": " + place;
            assertTrue(place.x() >= 0 && end <= screen, sample);
            assertTrue(place.x() >= right || end <= left, sample);
            assertTrue(place.width() >= PlanHud.MIN_WIDTH && place.scale() <= 1, sample);
        }
    }
    @Test void noRoomMeansNoPanel() { assertNull(SelectionController.Placement.beside(180, 2, 176)); }
}
