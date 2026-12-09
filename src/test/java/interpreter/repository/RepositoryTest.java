package interpreter.repository;

import interpreter.exceptions.MyException;
import interpreter.model.PrgState;
import interpreter.model.stmt.NopStmt;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RepositoryTest {
    @TempDir
    Path tempDir;

    @Test
    void getAndSetPrgListUseDefensiveCopies() {
        PrgState main = PrgState.of(new NopStmt());
        Repository repo = new Repository(main, tempDir.resolve("log.txt").toString());

        List<PrgState> fetched = repo.getPrgList();
        assertEquals(List.of(main), fetched);

        // Mutating the returned list must not alter the repository's internal list
        fetched.clear();
        assertEquals(1, repo.getPrgList().size());

        // Mutating a list passed into setPrgList must not alter the repository's internal list
        PrgState second = PrgState.of(new NopStmt());
        List<PrgState> updated = new ArrayList<>(List.of(main, second));
        repo.setPrgList(updated);
        updated.clear();

        assertEquals(List.of(main, second), repo.getPrgList());
    }

    @Test
    void logPrgStateExecWritesGivenStateWithId() throws MyException, IOException {
        PrgState state = PrgState.of(new NopStmt());
        Path logPath = tempDir.resolve("log.txt");
        Repository repo = new Repository(state, logPath.toString());

        repo.logPrgStateExec(state);

        String content = Files.readString(logPath);
        assertTrue(content.contains("Id: " + state.getId()));
        assertTrue(content.contains("ExeStack:"));
    }
}