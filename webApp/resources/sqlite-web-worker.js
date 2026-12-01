import initSqlJs from "https://cdn.jsdelivr.net/npm/sql.js@1.14.0/+esm";

const wasmBaseUrl = "https://cdn.jsdelivr.net/npm/sql.js@1.14.0/dist/";
const databases = new Map();
const statements = new Map();
let sqlPromise;
let nextDatabaseId = 0;
let nextStatementId = 0;

function getSql() {
    if (!sqlPromise) {
        sqlPromise = initSqlJs({
            locateFile: (file) => new URL(file, wasmBaseUrl).href,
        });
    }
    return sqlPromise;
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

function sqliteType(value) {
    if (value === null || value === undefined) return 5;
    if (value instanceof Uint8Array || value instanceof ArrayBuffer) return 4;
    if (typeof value === "string") return 3;
    if (typeof value === "number") return Number.isInteger(value) ? 1 : 2;
    return 5;
}

async function handleRequest(request) {
    const { id, data } = request;
    const { cmd } = data;

    switch (cmd) {
        case "open": {
            const SQL = await getSql();
            const databaseId = nextDatabaseId++;
            databases.set(databaseId, new SQL.Database());
            respond(id, { databaseId });
            break;
        }
        case "prepare": {
            const database = databases.get(data.databaseId);
            if (!database) throw new Error(`Unknown database ID: ${data.databaseId}`);

            const statementId = nextStatementId++;
            const statement = database.prepare(data.sql);
            statements.set(statementId, statement);
            respond(id, {
                statementId,
                parameterCount: 256,
                columnNames: statement.getColumnNames(),
            });
            break;
        }
        case "step": {
            const statement = statements.get(data.statementId);
            if (!statement) throw new Error(`Unknown statement ID: ${data.statementId}`);

            statement.reset();
            if (data.bindings?.length) statement.bind(data.bindings);

            const rows = [];
            while (statement.step()) rows.push(statement.get());
            const columnNames = statement.getColumnNames();
            const columnTypes = rows.length > 0
                ? rows[0].map(sqliteType)
                : columnNames.map(() => 5);

            respond(id, { rows, columnTypes });
            break;
        }
        case "close": {
            if (data.statementId != null) {
                const statement = statements.get(data.statementId);
                if (statement) {
                    statement.free();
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
            throw new Error(`Unknown SQLite worker command: ${cmd}`);
    }
}

self.addEventListener("message", async ({ data: request }) => {
    if (!request || !Number.isInteger(request.id) || !request.data || typeof request.data.cmd !== "string") {
        return;
    }

    try {
        await handleRequest(request);
    } catch (error) {
        if (request.data.cmd === "close") {
            console.error("Failed to close SQLite resource:", error);
        } else {
            respondWithError(request.id, error);
        }
    }
});
