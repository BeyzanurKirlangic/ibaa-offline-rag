const { app, BrowserWindow } = require("electron");
const path = require("path");

let splashWindow;
let mainWindow;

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

  mainWindow.loadURL("http://localhost:5173");
  mainWindow.setTitle("İBAA - İlkadım Belediyesi Bilgi Asistanı");

  mainWindow.once("ready-to-show", () => {
    setTimeout(() => {
      if (splashWindow) splashWindow.close();
      mainWindow.show();
    }, 2000);
  });
}

app.whenReady().then(() => {
  createSplashWindow();
  createMainWindow();
});