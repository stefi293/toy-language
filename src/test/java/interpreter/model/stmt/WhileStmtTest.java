package interpreter.model.stmt;

import interpreter.controller.Controller;
import interpreter.exceptions.MyException;
import interpreter.exceptions.StatementException;
import interpreter.model.PrgState;
import interpreter.model.exp.ArithExp;
import interpreter.model.exp.ArithOp;
import interpreter.model.exp.RelOp;
import interpreter.model.exp.RelationalExp;
import interpreter.model.exp.ValueExp;
import interpreter.model.exp.VarExp;
import interpreter.model.type.BoolType;
import interpreter.model.type.IntType;
import interpreter.model.value.BoolValue;
import interpreter.model.value.IntValue;
import interpreter.repository.Repository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class WhileStmtTest {

    @TempDir
    Path dir;

    private PrgState run(IStmt program) throws MyException, InterruptedException {
        PrgState state = PrgState.of(program);
        var repo = new Repository(state, dir.resolve("log.txt").toString());
        new Controller(repo, false).allStep();
        return state;
    }

    @Test
    void whileRunsZeroTimesWhenConditionIsInitiallyFalse() throws MyException, InterruptedException {
        IStmt program = new WhileStmt(
                new ValueExp(new BoolValue(false)),
                new PrintStmt(new ValueExp(new IntValue(1)))
        );

        PrgState state = run(program);
        assertTrue(state.getOut().toList().isEmpty());
    }

    @Test
    void whileRunsOnceWhenConditionBecomesFalseAfterFirstIteration() throws MyException, InterruptedException {
        IStmt program = new CompStmt(
                new VarDeclStmt("flag", new BoolType()),
                new CompStmt(
                        new AssignStmt("flag", new ValueExp(new BoolValue(true))),
                        new WhileStmt(
                                new VarExp("flag"),
                                new CompStmt(
                                        new PrintStmt(new ValueExp(new IntValue(1))),
                                        new AssignStmt("flag", new ValueExp(new BoolValue(false)))
                                )
                        )
                )
        );

        PrgState state = run(program);
        assertEquals(List.of(new IntValue(1)), state.getOut().toList());
    }

    @Test
    void whileRunsMultipleTimesUntilConditionIsFalse() throws MyException, InterruptedException {
        IStmt program = new CompStmt(
                new VarDeclStmt("v", new IntType()),
                new CompStmt(
                        new AssignStmt("v", new ValueExp(new IntValue(3))),
                        new WhileStmt(
                                new RelationalExp(RelOp.GT, new VarExp("v"), new ValueExp(new IntValue(0))),
                                new CompStmt(
                                        new PrintStmt(new VarExp("v")),
                                        new AssignStmt("v", new ArithExp(
                                                ArithOp.SUB, new VarExp("v"), new ValueExp(new IntValue(1))))
                                )
                        )
                )
        );

        PrgState state = run(program);
        assertEquals(
                List.of(new IntValue(3), new IntValue(2), new IntValue(1)),
                state.getOut().toList()
        );
    }

    @Test
    void whileWithNonBooleanConditionThrows() throws MyException {
        PrgState state = PrgState.of(new NopStmt());
        var loop = new WhileStmt(new ValueExp(new IntValue(1)), new NopStmt());
        assertThrows(StatementException.class, () -> loop.execute(state));
    }
}