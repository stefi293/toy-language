package interpreter.model.stmt;

import interpreter.exceptions.ExpressionException;
import interpreter.exceptions.MyException;
import interpreter.exceptions.StatementException;
import interpreter.model.PrgState;
import interpreter.model.exp.ReadHeapExp;
import interpreter.model.exp.ValueExp;
import interpreter.model.exp.VarExp;
import interpreter.model.type.IntType;
import interpreter.model.type.RefType;
import interpreter.model.value.BoolValue;
import interpreter.model.value.IntValue;
import interpreter.model.value.RefValue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class HeapStmtTest {
    private PrgState state;

    @BeforeEach
    void setup() throws MyException {
        state = PrgState.of(new NopStmt());
        new VarDeclStmt("v", new RefType(new IntType())).execute(state); // Ref int v -> (0, int)
    }

    // --- new(v, exp) tests ---

    @Test
    void newAllocatesAtAddressOneAndUpdatesTheVariable() throws MyException {
        new NewStmt("v", new ValueExp(new IntValue(20))).execute(state);
        assertEquals(new RefValue(1, new IntType()), state.getSymTable().lookup("v"));
        assertEquals(new IntValue(20), state.getHeap().get(1));
    }

    @Test
    void newWithUndeclaredVariableThrows() {
        assertThrows(StatementException.class,
                () -> new NewStmt("missing", new ValueExp(new IntValue(10))).execute(state));
    }

    @Test
    void newWithNonReferenceVariableThrows() throws MyException {
        new VarDeclStmt("x", new IntType()).execute(state);
        assertThrows(StatementException.class,
                () -> new NewStmt("x", new ValueExp(new IntValue(10))).execute(state));
    }

    @Test
    void newWithAValueOfTheWrongTypeThrows() {
        var exp = new ValueExp(new BoolValue(true));
        assertThrows(StatementException.class, () -> new NewStmt("v", exp).execute(state));
    }

    // --- rH(exp) tests ---

    @Test
    void readHeapReturnsStoredValue() throws MyException {
        new NewStmt("v", new ValueExp(new IntValue(42))).execute(state);
        var readExp = new ReadHeapExp(new VarExp("v"));
        assertEquals(new IntValue(42), readExp.eval(state.getSymTable(), state.getHeap()));
    }

    @Test
    void readHeapOnNonReferenceExpressionThrows() {
        var readExp = new ReadHeapExp(new ValueExp(new IntValue(5)));
        assertThrows(ExpressionException.class,
                () -> readExp.eval(state.getSymTable(), state.getHeap()));
    }

    @Test
    void readHeapOnUnallocatedAddressThrows() {
        // v is still (0, int) before new()
        var readExp = new ReadHeapExp(new VarExp("v"));
        assertThrows(ExpressionException.class,
                () -> readExp.eval(state.getSymTable(), state.getHeap()));
    }

    // --- wH(v, exp) tests ---

    @Test
    void writeHeapUpdatesExistingLocation() throws MyException {
        new NewStmt("v", new ValueExp(new IntValue(20))).execute(state);
        new WriteHeapStmt("v", new ValueExp(new IntValue(99))).execute(state);
        assertEquals(new IntValue(99), state.getHeap().get(1));
    }

    @Test
    void writeHeapWithUndeclaredVariableThrows() {
        assertThrows(StatementException.class,
                () -> new WriteHeapStmt("missing", new ValueExp(new IntValue(10))).execute(state));
    }

    @Test
    void writeHeapWithNonReferenceVariableThrows() throws MyException {
        new VarDeclStmt("x", new IntType()).execute(state);
        assertThrows(StatementException.class,
                () -> new WriteHeapStmt("x", new ValueExp(new IntValue(10))).execute(state));
    }

    @Test
    void writeHeapOnAddressNotInHeapThrows() {
        // v is (0, int), not in heap
        assertThrows(StatementException.class,
                () -> new WriteHeapStmt("v", new ValueExp(new IntValue(10))).execute(state));
    }

    @Test
    void writeHeapWithWrongValueTypeThrows() throws MyException {
        new NewStmt("v", new ValueExp(new IntValue(20))).execute(state);
        assertThrows(StatementException.class,
                () -> new WriteHeapStmt("v", new ValueExp(new BoolValue(false))).execute(state));
    }
}