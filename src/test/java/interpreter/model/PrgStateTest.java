package interpreter.model;

import interpreter.exceptions.MyException;
import interpreter.exceptions.StatementException;
import interpreter.model.exp.ValueExp;
import interpreter.model.stmt.AssignStmt;
import interpreter.model.stmt.CompStmt;
import interpreter.model.stmt.NopStmt;
import interpreter.model.stmt.VarDeclStmt;
import interpreter.model.type.IntType;
import interpreter.model.value.IntValue;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PrgStateTest {

    @Test
    void assignsDistinctIdsToNewProgramStates() {
        PrgState first = PrgState.of(new NopStmt());
        PrgState second = PrgState.of(new NopStmt());

        assertNotEquals(first.getId(), second.getId());
        assertTrue(first.toLogString().startsWith("Id: " + first.getId()));
        assertTrue(first.toString().contains("Id: " + first.getId()));
    }

    @Test
    void isNotCompletedReflectsExecutionStackState() throws MyException {
        PrgState state = PrgState.of(new NopStmt());
        assertTrue(state.isNotCompleted());

        state.oneStep();
        assertFalse(state.isNotCompleted());
    }

    @Test
    void oneStepExecutesTopStatement() throws MyException {
        PrgState state = PrgState.of(new CompStmt(
                new VarDeclStmt("x", new IntType()),
                new AssignStmt("x", new ValueExp(new IntValue(7)))
        ));

        assertTrue(state.oneStep().isEmpty()); // unfolds CompStmt
        assertTrue(state.oneStep().isEmpty()); // executes VarDeclStmt
        assertTrue(state.oneStep().isEmpty()); // executes AssignStmt
        assertEquals(new IntValue(7), state.getSymTable().lookup("x"));
    }

    @Test
    void oneStepOnEmptyStackThrowsStatementException() throws MyException {
        PrgState state = PrgState.of(new NopStmt());
        state.oneStep();

        assertThrows(StatementException.class, state::oneStep);
    }
}