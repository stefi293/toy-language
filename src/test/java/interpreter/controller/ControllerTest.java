package interpreter.controller;

import interpreter.exceptions.MyException;
import interpreter.exceptions.StatementException;
import interpreter.model.PrgState;
import interpreter.model.exp.ReadHeapExp;
import interpreter.model.exp.ValueExp;
import interpreter.model.exp.VarExp;
import interpreter.model.stmt.CompStmt;
import interpreter.model.stmt.ForkStmt;
import interpreter.model.stmt.IStmt;
import interpreter.model.stmt.NewStmt;
import interpreter.model.stmt.NopStmt;
import interpreter.model.stmt.PrintStmt;
import interpreter.model.stmt.VarDeclStmt;
import interpreter.model.type.IntType;
import interpreter.model.type.RefType;
import interpreter.model.value.IntValue;
import interpreter.model.value.RefValue;
import interpreter.repository.Repository;
import interpreter.view.Examples;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ControllerTest {
    @TempDir
    Path dir;

    private PrgState run(IStmt program) throws MyException, InterruptedException {
        PrgState state = PrgState.of(program);
        var repo = new Repository(state, dir.resolve("log.txt").toString());
        new Controller(repo, false).allStep();
        return state;
    }

    @Test
    void example1PrintsTwo() throws MyException, InterruptedException {
        PrgState state = run(Examples.EX1);
        assertTrue(state.getExeStack().isEmpty());
        assertEquals(1, state.getOut().size());
        assertEquals(new IntValue(2), state.getOut().get(0));
    }

    @Test
    void example2PrintsEighteen() throws MyException, InterruptedException {
        PrgState state = run(Examples.EX2);
        assertTrue(state.getExeStack().isEmpty());
        assertEquals(1, state.getOut().size());
        assertEquals(new IntValue(18), state.getOut().get(0));
    }

    @Test
    void example3PrintsTwo() throws MyException, InterruptedException {
        PrgState state = run(Examples.EX3);
        assertTrue(state.getExeStack().isEmpty());
        assertEquals(1, state.getOut().size());
        assertEquals(new IntValue(2), state.getOut().get(0));
    }

    @Test
    void oneStepOnEmptyStackThrowsException() {
        PrgState state = PrgState.of(new NopStmt());

        try {
            // Pop the initial NopStmt to empty the stack
            state.oneStep();
            assertFalse(state.isNotCompleted());

            // The stack is now empty, so calling oneStep again should throw
            assertThrows(StatementException.class, state::oneStep);
        } catch (MyException e) {
            fail("The first valid step should not have thrown an exception.");
        }
    }

    @Test
    void logFileContainsTheFourSectionsInOrder() throws Exception {
        run(Examples.EX1);
        String log = Files.readString(dir.resolve("log.txt"));

        int a = log.indexOf("ExeStack:");
        int b = log.indexOf("SymTable:");
        int c = log.indexOf("Out:");
        int d = log.indexOf("FileTable:");

        assertTrue(0 <= a && a < b && b < c && c < d,
                "Log file is missing sections or they are in the wrong order.");
    }

    @Test
    void logFileContainsTheFiveSectionsInOrder() throws Exception {
        run(Examples.EX1);
        String log = Files.readString(dir.resolve("log.txt"));

        int a = log.indexOf("ExeStack:");
        int b = log.indexOf("SymTable:");
        int c = log.indexOf("Out:");
        int d = log.indexOf("FileTable:");
        int e = log.indexOf("Heap:");

        assertTrue(0 <= a && a < b && b < c && c < d && d < e,
                "Log file is missing sections or they are in the wrong order.");
    }

    @Test
    void ex6AllocatesNestedReferencesAndPrintsThem() throws MyException, InterruptedException {
        PrgState state = run(Examples.EX6);

        assertEquals(
                List.of(new RefValue(1, new IntType()), new RefValue(2, new RefType(new IntType()))),
                state.getOut().toList()
        );
        assertEquals(new IntValue(20), state.getHeap().get(1));
        assertEquals(new RefValue(1, new IntType()), state.getHeap().get(2));
        assertEquals(new RefValue(1, new IntType()), state.getSymTable().lookup("v"));
        assertEquals(new RefValue(2, new RefType(new IntType())), state.getSymTable().lookup("a"));
    }

    @Test
    void ex7ReadsSingleAndNestedHeapReferences() throws MyException, InterruptedException {
        PrgState state = run(Examples.EX7);

        assertEquals(List.of(new IntValue(20), new IntValue(25)), state.getOut().toList());
    }

    @Test
    void ex8ModifiesHeapLocationWithWriteHeap() throws MyException, InterruptedException {
        PrgState state = run(Examples.EX8);

        assertEquals(List.of(new IntValue(20), new IntValue(35)), state.getOut().toList());
        assertEquals(new IntValue(30), state.getHeap().get(1));
    }

    @Test
    void ex9PreservesIndirectlyReachableAddressWithSafeGarbageCollector() throws MyException, InterruptedException {
        PrgState state = run(Examples.EX9);

        assertEquals(List.of(new IntValue(20)), state.getOut().toList());
    }

    @Test
    void ex10ExecutesWhileLoopCountdown() throws MyException, InterruptedException {
        PrgState state = run(Examples.EX10);

        assertEquals(
                List.of(new IntValue(4), new IntValue(3), new IntValue(2), new IntValue(1), new IntValue(0)),
                state.getOut().toList()
        );
    }

    @Test
    void removeCompletedPrgFiltersFinishedThreads() throws MyException {
        PrgState finished = PrgState.of(new NopStmt());
        finished.oneStep();
        PrgState running = PrgState.of(new NopStmt());

        Controller ctrl = new Controller(new Repository(running, dir.resolve("log.txt").toString()), false);
        List<PrgState> active = ctrl.removeCompletedPrg(List.of(finished, running));

        assertEquals(List.of(running), active);
    }

    @Test
    void ex11RunsConcurrentThreadsAndProducesExpectedState() throws MyException, InterruptedException {
        PrgState main = run(Examples.EX11);

        assertEquals(new IntValue(10), main.getSymTable().lookup("v"));
        assertEquals(new IntValue(30), main.getHeap().get(1));
        assertEquals(
                List.of(new IntValue(10), new IntValue(30), new IntValue(32), new IntValue(30)),
                main.getOut().toList()
        );
    }

    @Test
    void garbageCollectorPreservesAddressReachableOnlyFromChildThread() throws MyException, InterruptedException {
        IStmt program = new CompStmt(
                new VarDeclStmt("a", new RefType(new IntType())),
                new CompStmt(
                        new NewStmt("a", new ValueExp(new IntValue(99))),
                        new CompStmt(
                                new ForkStmt(new CompStmt(
                                        new NopStmt(),
                                        new PrintStmt(new ReadHeapExp(new VarExp("a")))
                                )),
                                new NewStmt("a", new ValueExp(new IntValue(55)))
                        )
                )
        );

        PrgState main = run(program);

        assertTrue(main.getHeap().isDefined(1));
        assertEquals(new IntValue(99), main.getHeap().get(1));
        assertEquals(List.of(new IntValue(99)), main.getOut().toList());
    }
}