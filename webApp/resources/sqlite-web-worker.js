import sqlite3InitModule from "./sqlite-wasm/index.mjs";

const databases = new Map();
const statements = new Map();
let sqlitePromise;
let opfsPool;
let nextDatabaseId = 0;
let nextStatementId = 0;
let requestQueue = Promise.resolve();

function getSqlite() {
    if (!sqlitePromise) {
        sqlitePromise = (async () => {
            const sqlite3 = await sqlite3InitModule();
            try {
                opfsPool = await sqlite3.installOpfsSAHPoolVfs();
            } catch (error) {
                console.warn("SQLite OPFS is unavailable; using an in-memory database:", error);
            }
            return sqlite3;
        })();
    }
    return sqlitePromise;
}

function respond(id, data) {
    self.postMessage({ id, data });
}

function respondWithError(id, error) {
    self.postMessage({
        id,
        error: error instanceof Error ? error.message : String(error),
    });
}

async function handleRequest(request) {
    const { id, data } = request;
    const sqlite3 = await getSqlite();

    switch (data.cmd) {
        case "open": {
            const databaseId = nextDatabaseId++;
            const fileName = data.fileName || "item_database.db";
            const databasePath = fileName.startsWith("/") ? fileName : `/${fileName}`;
            let database;

            if (opfsPool) {
                try {
                    database = new opfsPool.OpfsSAHPoolDb(databasePath);
                } catch (error) {
                    console.warn(`Could not open persistent SQLite database ${databasePath}; using memory:`, error);
                }
            }
            database ??= new sqlite3.oo1.DB(":memory:", "c");
            databases.set(databaseId, database);
            respond(id, { databaseId });
            break;
        }
        case "prepare": {
            const database = databases.get(data.databaseId);
            if (!database) throw new Error(`Unknown database ID: ${data.databaseId}`);

            const statementId = nextStatementId++;
            const statement = database.prepare(data.sql);
            const columnNames = [];
            for (let index = 0; index < statement.columnCount; index++) {
                columnNames.push(sqlite3.capi.sqlite3_column_name(statement, index));
            }
            statements.set(statementId, statement);
            respond(id, {
                statementId,
                parameterCount: sqlite3.capi.sqlite3_bind_parameter_count(statement),
                columnNames,
            });
            break;
        }
        case "step": {
            const statement = statements.get(data.statementId);
            if (!statement) throw new Error(`Unknown statement ID: ${data.statementId}`);

            statement.reset();
            statement.clearBindings();
            for (let index = 0; index < (data.bindings?.length ?? 0); index++) {
                statement.bind(index + 1, data.bindings[index]);
            }

            const rows = [];
            const columnTypes = [];
            while (statement.step()) {
                if (columnTypes.length === 0) {
                    for (let index = 0; index < statement.columnCount; index++) {
                        columnTypes.push(sqlite3.capi.sqlite3_column_type(statement, index));
                    }
                }
                rows.push(statement.get([]));
            }

            respond(id, { rows, columnTypes });
            break;
        }
        case "close": {
            if (data.statementId != null) {
                const statement = statements.get(data.statementId);
                if (statement) {
                    statement.finalize();
                    statements.delete(data.statementId);
                }
            }
            if (data.databaseId != null) {
                const database = databases.get(data.databaseId);
                if (database) {
                    database.close();
                    databases.delete(data.databaseId);
                }
            }
            break;
        }
        default:
            throw new Error(`Unknown SQLite worker command: ${data.cmd}`);
    }
}

self.addEventListener("message", ({ data: request }) => {
    if (!request || !Number.isInteger(request.id) || !request.data || typeof request.data.cmd !== "string") {
        return;
    }

    requestQueue = requestQueue.then(() => handleRequest(request)).catch((error) => {
        if (request.data.cmd === "close") {
            console.error("Failed to close SQLite resource:", error);
        } else {
            respondWithError(request.id, error);
        }
    });
});
