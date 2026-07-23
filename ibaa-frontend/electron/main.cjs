const fs = require("fs");
const { app, BrowserWindow, dialog } = require("electron");
const { spawn } = require("child_process");
const path = require("path");
const http = require("http");

let splashWindow;
let mainWindow;
let backendProcess;
let isQuitting = false;

const BACKEND_URL = "http://localhost:8080";
const BACKEND_WAIT_TIMEOUT_MS = 60_000;

function createSplashWindow() {
  splashWindow = new BrowserWindow({
    width: 420,
    height: 420,
    frame: false,
    alwaysOnTop: true,
    resizable: false,
    transparent: false,
    icon: path.join(__dirname, "../assets/ibaa-logo.ico"),
  });

  splashWindow.loadFile(path.join(__dirname, "splash.html"));
}

function ensureDataDirectories() {
  const baseDirectory = app.isPackaged
    ? path.join(path.dirname(process.execPath), "data")
    : path.join(__dirname, "../../ibaa-backend/data");

  const directories = [
    baseDirectory,
    path.join(baseDirectory, "database"),
    path.join(baseDirectory, "documents"),
    path.join(baseDirectory, "page-images"),
    path.join(baseDirectory, "vectors"),
  ];

  for (const directory of directories) {
    fs.mkdirSync(directory, { recursive: true });
  }
}

function getBackendJarPath() {
  if (app.isPackaged) {
    return path.join(
      process.resourcesPath,
      "backend",
      "ibaa-backend-0.0.1-SNAPSHOT.jar"
    );
  }

  return path.join(
    __dirname,
    "../../ibaa-backend/target/ibaa-backend-0.0.1-SNAPSHOT.jar"
  );
}

function startBackend() {
  const jarPath = getBackendJarPath();

  console.log("Backend JAR yolu:", jarPath);

  backendProcess = spawn("java", ["-jar", jarPath], {
    cwd: app.isPackaged
      ? path.dirname(process.execPath)
      : path.join(__dirname, "../../ibaa-backend"),
    windowsHide: true,
    stdio: "inherit",
    
  });

  console.log("Backend PID:", backendProcess.pid);

  backendProcess.on("error", (error) => {
    console.error("Backend başlatılamadı:", error);

    dialog.showErrorBox(
      "Backend başlatılamadı",
      "Java'nın bilgisayarda kurulu ve PATH'e ekli olduğundan emin olun.\n\n" +
        error.message
    );
  });

  backendProcess.on("exit", (code, signal) => {
    console.error("BACKEND EXIT");
    console.error("Exit Code :", code);
    console.error("Signal    :", signal);
   
  });
}

function isBackendReady() {
  return new Promise((resolve) => {
    const request = http.get(BACKEND_URL, (response) => {
      response.resume();
      resolve(true);
    });

    request.setTimeout(1500);

    request.on("timeout", () => {
      request.destroy();
      resolve(false);
    });

    request.on("error", () => {
      resolve(false);
    });
  });
}

async function waitForBackend() {
  const startedAt = Date.now();

  while (Date.now() - startedAt < BACKEND_WAIT_TIMEOUT_MS) {
    if (await isBackendReady()) {
      return true;
    }

    await new Promise((resolve) => setTimeout(resolve, 1000));
  }

  return false;
}

function createMainWindow() {
  mainWindow = new BrowserWindow({
    width: 1500,
    height: 900,
    minWidth: 1200,
    minHeight: 760,
    icon: path.join(__dirname, "../assets/ibaa-logo.ico"),
    autoHideMenuBar: true,
    show: false,
    webPreferences: {
      nodeIntegration: false,
      contextIsolation: true,
    },
  });

  if (app.isPackaged) {
    mainWindow.loadFile(path.join(__dirname, "../dist/index.html"));
  } else {
    mainWindow.loadURL("http://localhost:5173");
  }

  mainWindow.setTitle("İBAA - İlkadım Belediyesi Bilgi Asistanı");

  mainWindow.once("ready-to-show", () => {
    if (splashWindow && !splashWindow.isDestroyed()) {
      splashWindow.close();
    }

    mainWindow.show();
  });

  mainWindow.on("closed", () => {
    mainWindow = null;
  });
}

function stopBackend() {
  if (backendProcess && !backendProcess.killed) {
    backendProcess.kill();
    backendProcess = null;
  }
}

app.whenReady().then(async () => {
  ensureDataDirectories();
  createSplashWindow();
  startBackend();

  const backendReady = await waitForBackend();

  if (!backendReady) {
    if (splashWindow && !splashWindow.isDestroyed()) {
      splashWindow.close();
    }

    dialog.showErrorBox(
      "Backend başlatılamadı",
      "İBAA backend servisi 60 saniye içinde hazır olmadı. Java ve Ollama kurulumunu kontrol edin."
    );

    app.quit();
    return;
  }

  createMainWindow();
});

app.on("before-quit", () => {
  isQuitting = true;
  stopBackend();
});

app.on("window-all-closed", () => {
  app.quit();
});