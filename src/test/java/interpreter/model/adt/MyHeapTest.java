package interpreter.model.adt;

import interpreter.exceptions.ADTException;
import interpreter.model.value.IntValue;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class MyHeapTest {

    @Test
    void allocateAssignsSequentialAddressesStartingAtOne() throws ADTException {
        IHeap heap = new MyHeap();

        int addr1 = heap.allocate(new IntValue(10));
        int addr2 = heap.allocate(new IntValue(20));
        int addr3 = heap.allocate(new IntValue(30));

        assertEquals(1, addr1);
        assertEquals(2, addr2);
        assertEquals(3, addr3);
        assertEquals(new IntValue(10), heap.get(1));
        assertEquals(new IntValue(20), heap.get(2));
        assertEquals(new IntValue(30), heap.get(3));
    }

    @Test
    void getAndUpdateOnMissingAddressThrowADTException() throws ADTException {
        IHeap heap = new MyHeap();
        heap.allocate(new IntValue(10));

        assertThrows(ADTException.class, () -> heap.get(0));
        assertThrows(ADTException.class, () -> heap.get(99));
        assertThrows(ADTException.class, () -> heap.update(0, new IntValue(5)));
        assertThrows(ADTException.class, () -> heap.update(99, new IntValue(5)));
    }

    @Test
    void updateModifiesExistingLocation() throws ADTException {
        IHeap heap = new MyHeap();
        int addr = heap.allocate(new IntValue(10));

        heap.update(addr, new IntValue(99));

        assertEquals(new IntValue(99), heap.get(addr));
        assertTrue(heap.isDefined(addr));
        assertFalse(heap.isDefined(2));
    }

    @Test
    void setContentReplacesHeapEntries() throws ADTException {
        IHeap heap = new MyHeap();
        heap.allocate(new IntValue(10));
        heap.allocate(new IntValue(20));

        heap.setContent(Map.of(2, new IntValue(20)));

        assertFalse(heap.isDefined(1));
        assertEquals(new IntValue(20), heap.get(2));
    }
}