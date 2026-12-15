
const { spawnSync } = require("child_process");
const fs = require("fs");
const path = require("path");

// ==========================================
// CONFIGURATION
// ==========================================

const INSTRUMENT = "xauusd";
const TIMEFRAME = "s1";

const DEFAULT_START_DATE = "2020-01-01";
const DEFAULT_END_DATE = "2026-12-15"; // Exclusive

const DEFAULT_PRICE_TYPES = ["bid", "ask"];

const MAX_ATTEMPTS = 3;
const RETRY_DELAY_MS = 3000;
const DOWNLOAD_PAUSE_MS = 1000;

const EXPECTED_HEADER = "timestamp,open,high,low,close,volume";

const CLI_PATH = path.join(
    __dirname,
    "node_modules",
    ".bin",
    "dukascopy-node"
);

const DATA_FOLDER = path.join(__dirname, "data");
const MANIFEST_PATH = path.join(DATA_FOLDER, "download-manifest.json");

// ==========================================
// DATE HELPERS
// ==========================================

function sleep(ms) {
    return new Promise(resolve => setTimeout(resolve, ms));
}

function parseDate(dateString) {
    const date = new Date(`${dateString}T00:00:00.000Z`);

    if (
        Number.isNaN(date.getTime()) ||
        date.toISOString().slice(0, 10) !== dateString
    ) {
        throw new Error(`Invalid date: ${dateString}`);
    }

    return date;
}

function formatDate(date) {
    return date.toISOString().slice(0, 10);
}

function getNextDate(dateString) {
    const date = parseDate(dateString);
    date.setUTCDate(date.getUTCDate() + 1);
    return formatDate(date);
}

function getDates(startDate, endDate) {
    const dates = [];
    const current = parseDate(startDate);
    const end = parseDate(endDate);

    if (current >= end) {
        throw new Error("End date must be later than start date.");
    }

    while (current < end) {
        dates.push(formatDate(current));
        current.setUTCDate(current.getUTCDate() + 1);
    }

    return dates;
}

// ==========================================
// FILE HELPERS
// ==========================================

function getOutputFile(date, priceType) {
    const folder = path.join(
        DATA_FOLDER,
        TIMEFRAME,
        priceType
    );

    fs.mkdirSync(folder, { recursive: true });

    const nextDate = getNextDate(date);

    const file = path.join(
        folder,
        `${INSTRUMENT}-${TIMEFRAME}-${priceType}-${date}-${nextDate}.csv`
    );

    return { folder, file };
}

// ==========================================
// MANIFEST
// ==========================================

function loadManifest() {
    fs.mkdirSync(DATA_FOLDER, { recursive: true });

    if (!fs.existsSync(MANIFEST_PATH)) {
        return {
            instrument: INSTRUMENT,
            timeframe: TIMEFRAME,
            updatedAt: new Date().toISOString(),
            downloads: {}
        };
    }

    const manifest = JSON.parse(
        fs.readFileSync(MANIFEST_PATH, "utf8")
    );

    if (!manifest.downloads) {
        manifest.downloads = {};
    }

    return manifest;
}

function saveManifest(manifest) {
    manifest.updatedAt = new Date().toISOString();

    const temporaryPath = `${MANIFEST_PATH}.tmp`;

    fs.writeFileSync(
        temporaryPath,
        JSON.stringify(manifest, null, 2)
    );

    fs.renameSync(temporaryPath, MANIFEST_PATH);
}

function manifestKey(date, priceType) {
    return `${priceType}:${date}`;
}

function updateManifest(manifest, date, priceType, details) {
    manifest.downloads[manifestKey(date, priceType)] = {
        date,
        priceType,
        ...details,
        updatedAt: new Date().toISOString()
    };

    saveManifest(manifest);
}

// ==========================================
// CSV VALIDATION
// ==========================================

function validateCsv(file) {
    if (!fs.existsSync(file)) {
        return {
            valid: false,
            reason: "Output file does not exist."
        };
    }

    const stats = fs.statSync(file);

    if (stats.size === 0) {
        return {
            valid: true,
            status: "SUCCESS_EMPTY",
            recordCount: 0,
            fileSize: 0
        };
    }

    const content = fs.readFileSync(file, "utf8");
    const lines = content.split(/\r?\n/);

    const header = lines[0].replace(/^\uFEFF/, "");

    if (header !== EXPECTED_HEADER) {
        return {
            valid: false,
            reason: `Unexpected CSV header: ${header}`
        };
    }

    const recordCount = lines
        .slice(1)
        .filter(line => line.trim().length > 0).length;

    return {
        valid: true,
        status: "SUCCESS_DATA",
        recordCount,
        fileSize: stats.size
    };
}

// ==========================================
// RESUME VALIDATION
// ==========================================

function isAlreadyCompleted(manifest, date, priceType, file) {
    const entry = manifest.downloads[
        manifestKey(date, priceType)
        ];

    if (!entry) return false;

    if (
        entry.status !== "SUCCESS_DATA" &&
        entry.status !== "SUCCESS_EMPTY"
    ) {
        return false;
    }

    if (!fs.existsSync(file)) return false;

    const stats = fs.statSync(file);

    if (stats.size !== entry.fileSize) return false;

    const validation = validateCsv(file);

    return (
        validation.valid &&
        validation.status === entry.status &&
        validation.recordCount === entry.recordCount
    );
}

// ==========================================
// DISPLAY HELPERS
// ==========================================

function formatDuration(milliseconds) {
    const totalSeconds = Math.max(
        0,
        Math.round(milliseconds / 1000)
    );

    const hours = Math.floor(totalSeconds / 3600);
    const minutes = Math.floor((totalSeconds % 3600) / 60);
    const seconds = totalSeconds % 60;

    if (hours > 0) {
        return `${hours}h ${minutes}m ${seconds}s`;
    }

    if (minutes > 0) {
        return `${minutes}m ${seconds}s`;
    }

    return `${seconds}s`;
}

function printProgress(stats, totalTasks, startTime) {
    const processed =
        stats.completed + stats.skipped + stats.failed;

    const percentage = (processed / totalTasks) * 100;

    const elapsed = Date.now() - startTime;

    let eta = "Calculating...";

    if (stats.completed > 0) {
        const averageDownloadTime =
            stats.downloadTimeTotal / stats.completed;

        const remaining = totalTasks - processed;

        eta = formatDuration(
            remaining * averageDownloadTime
        );
    }

    console.log("");
    console.log("------------------------------------");
    console.log(`Overall progress: ${percentage.toFixed(2)}%`);
    console.log(`Tasks processed: ${processed}/${totalTasks}`);
    console.log(`Newly completed: ${stats.completed}`);
    console.log(`Already verified: ${stats.skipped}`);
    console.log(`Failed: ${stats.failed}`);
    console.log(`Elapsed time: ${formatDuration(elapsed)}`);
    console.log(`Estimated remaining: ${eta}`);

    for (const priceType of ["bid", "ask"]) {
        const item = stats.byPriceType[priceType];

        console.log(
            `${priceType.toUpperCase()}: ` +
            `${item.completed} downloaded, ` +
            `${item.skipped} skipped, ` +
            `${item.failed} failed`
        );
    }

    console.log("------------------------------------");
}

// ==========================================
// DOWNLOAD ONE DAY
// ==========================================

async function downloadDay(manifest, date, priceType) {
    const { folder, file } = getOutputFile(date, priceType);
    const nextDate = getNextDate(date);

    if (fs.existsSync(file)) {
        fs.unlinkSync(file);
    }

    for (let attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
        const attemptStart = Date.now();

        console.log("");
        console.log(
            `Downloading ${date} ${priceType} - Attempt ${attempt}/${MAX_ATTEMPTS}`
        );

        updateManifest(manifest, date, priceType, {
            status: "IN_PROGRESS",
            attempt,
            file: path.relative(__dirname, file)
        });

        const args = [
            "-i", INSTRUMENT,
            "-from", date,
            "-to", nextDate,
            "-t", TIMEFRAME,
            "-p", priceType,
            "-v",
            "-vu", "units",
            "-fl",
            "-f", "csv",
            "-dir", folder,
            "-r", "2",
            "-rp", "1000"
        ];

        const result = spawnSync(CLI_PATH, args, {
            cwd: __dirname,
            stdio: "inherit"
        });

        if (result.error) {
            console.error(result.error.message);
        }

        if (result.status === 0) {
            const validation = validateCsv(file);

            if (validation.valid) {
                updateManifest(manifest, date, priceType, {
                    status: validation.status,
                    attempt,
                    recordCount: validation.recordCount,
                    fileSize: validation.fileSize,
                    file: path.relative(__dirname, file),
                    error: null
                });

                const duration = Date.now() - attemptStart;

                console.log(
                    `COMPLETED: ${date} ${priceType} - ` +
                    `${validation.recordCount} records`
                );

                return {
                    success: true,
                    duration,
                    recordCount: validation.recordCount
                };
            }

            console.error(
                `CSV validation failed: ${validation.reason}`
            );
        } else {
            console.error(
                `Downloader exit status: ${result.status}`
            );
        }

        if (fs.existsSync(file)) {
            fs.unlinkSync(file);
        }

        updateManifest(manifest, date, priceType, {
            status: "FAILED",
            attempt,
            file: path.relative(__dirname, file),
            error: result.error
                ? result.error.message
                : `CLI exit status: ${result.status}`
        });

        if (attempt < MAX_ATTEMPTS) {
            console.log("Waiting before retry...");
            await sleep(RETRY_DELAY_MS);
        }
    }

    return {
        success: false,
        duration: 0,
        recordCount: 0
    };
}

// ==========================================
// MAIN
// ==========================================

async function main() {
    const startDate = process.argv[2] || DEFAULT_START_DATE;
    const endDate = process.argv[3] || DEFAULT_END_DATE;

    const priceTypes = process.argv[4]
        ? [process.argv[4].toLowerCase()]
        : DEFAULT_PRICE_TYPES;

    if (!fs.existsSync(CLI_PATH)) {
        throw new Error("Dukascopy CLI not found. Run npm install.");
    }

    if (!priceTypes.every(type => ["bid", "ask"].includes(type))) {
        throw new Error("Price type must be bid or ask.");
    }

    const dates = getDates(startDate, endDate);
    const totalTasks = dates.length * priceTypes.length;

    const manifest = loadManifest();
    const startTime = Date.now();

    const stats = {
        completed: 0,
        skipped: 0,
        failed: 0,
        downloadTimeTotal: 0,
        byPriceType: {
            bid: { completed: 0, skipped: 0, failed: 0 },
            ask: { completed: 0, skipped: 0, failed: 0 }
        }
    };

    console.log("====================================");
    console.log("DUKASCOPY HISTORICAL DATA DOWNLOADER");
    console.log("====================================");
    console.log(`Instrument: ${INSTRUMENT}`);
    console.log(`Timeframe: ${TIMEFRAME}`);
    console.log(`Start: ${startDate}`);
    console.log(`End (exclusive): ${endDate}`);
    console.log(`Price types: ${priceTypes.join(", ")}`);
    console.log(`Days per price type: ${dates.length}`);
    console.log(`Total tasks: ${totalTasks}`);
    console.log(`Manifest: ${MANIFEST_PATH}`);
    console.log("====================================");

    for (const priceType of priceTypes) {
        for (const date of dates) {
            const { file } = getOutputFile(date, priceType);

            if (
                isAlreadyCompleted(
                    manifest,
                    date,
                    priceType,
                    file
                )
            ) {
                stats.skipped++;
                stats.byPriceType[priceType].skipped++;

                console.log(
                    `SKIPPED (verified): ${date} ${priceType}`
                );

                printProgress(stats, totalTasks, startTime);
                continue;
            }

            const result = await downloadDay(
                manifest,
                date,
                priceType
            );

            if (result.success) {
                stats.completed++;
                stats.byPriceType[priceType].completed++;
                stats.downloadTimeTotal += result.duration;
            } else {
                stats.failed++;
                stats.byPriceType[priceType].failed++;

                console.error(
                    `STOPPED at failed date: ${date} ${priceType}`
                );

                printProgress(stats, totalTasks, startTime);
                break;
            }

            printProgress(stats, totalTasks, startTime);

            await sleep(DOWNLOAD_PAUSE_MS);
        }

        if (stats.failed > 0) {
            break;
        }
    }

    console.log("");
    console.log("====================================");
    console.log("FINAL DOWNLOAD SUMMARY");
    console.log(`Total tasks: ${totalTasks}`);
    console.log(`Newly completed: ${stats.completed}`);
    console.log(`Already verified: ${stats.skipped}`);
    console.log(`Failed: ${stats.failed}`);
    console.log(
        `Elapsed time: ${formatDuration(Date.now() - startTime)}`
    );
    console.log("====================================");

    if (stats.failed > 0) {
        process.exitCode = 1;
    }
}

main().catch(error => {
    console.error("Downloader error:", error.message);
    process.exitCode = 1;
});
