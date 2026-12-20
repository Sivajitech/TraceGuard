const STORAGE_KEYS = {
  device: "phone-recovery-demo-device",
  location: "phone-recovery-demo-location",
};

const deviceForm = document.querySelector("#device-form");
const deviceNameInput = document.querySelector("#device-name");
const deviceStatus = document.querySelector("#device-status");
const registeredDevice = document.querySelector("#registered-device");
const deviceIdElement = document.querySelector("#device-id");
const registeredName = document.querySelector("#registered-name");
const locateButton = document.querySelector("#locate-button");
const message = document.querySelector("#message");
const locationDetails = document.querySelector("#location-details");
const coordinates = document.querySelector("#coordinates");
const recordedAt = document.querySelector("#recorded-at");
const mapLink = document.querySelector("#map-link");

function readStoredValue(key) {
  try {
    const value = localStorage.getItem(key);
    return value ? JSON.parse(value) : null;
  } catch {
    setMessage("Saved demo data could not be read. Check your browser storage settings and reload the page.", true);
    return null;
  }
}

function saveValue(key, value) {
  try {
    localStorage.setItem(key, JSON.stringify(value));
    return true;
  } catch {
    setMessage("This browser could not save the demo data. Check your storage settings and try again.", true);
    return false;
  }
}

function createDeviceId() {
  if (typeof crypto.randomUUID === "function") {
    return crypto.randomUUID();
  }

  const bytes = new Uint8Array(16);
  crypto.getRandomValues(bytes);
  bytes[6] = (bytes[6] & 0x0f) | 0x40;
  bytes[8] = (bytes[8] & 0x3f) | 0x80;

  const hex = Array.from(bytes, (byte) => byte.toString(16).padStart(2, "0")).join("");
  return `${hex.slice(0, 8)}-${hex.slice(8, 12)}-${hex.slice(12, 16)}-${hex.slice(16, 20)}-${hex.slice(20)}`;
}

function setMessage(text, isError = false) {
  message.textContent = text;
  message.classList.toggle("is-error", isError);
}

function renderDevice(device) {
  const isRegistered = Boolean(device);
  deviceStatus.textContent = isRegistered ? "Registered in this browser" : "Not registered";
  deviceStatus.classList.toggle("is-ready", isRegistered);
  registeredDevice.hidden = !isRegistered;
  locateButton.disabled = !isRegistered;

  if (isRegistered) {
    deviceIdElement.textContent = device.id;
    registeredName.textContent = device.name;
    deviceNameInput.value = device.name;
  }
}

function renderLocation(location) {
  if (!location) {
    locationDetails.hidden = true;
    return;
  }

  const latitude = Number(location.latitude);
  const longitude = Number(location.longitude);
  if (!Number.isFinite(latitude) || !Number.isFinite(longitude) || !location.recordedAt) {
    locationDetails.hidden = true;
    return;
  }

  coordinates.textContent = `${latitude.toFixed(5)}, ${longitude.toFixed(5)}`;
  recordedAt.textContent = new Date(location.recordedAt).toLocaleString();
  mapLink.href = `https://www.openstreetmap.org/?mlat=${encodeURIComponent(latitude)}&mlon=${encodeURIComponent(longitude)}#map=16/${encodeURIComponent(latitude)}/${encodeURIComponent(longitude)}`;
  locationDetails.hidden = false;
}

function loadSavedData() {
  const device = readStoredValue(STORAGE_KEYS.device);
  const location = readStoredValue(STORAGE_KEYS.location);
  renderDevice(device);
  renderLocation(location);

  if (location) {
    setMessage("Showing the last location recorded in this browser. Request a new location to update it.");
  }
}

deviceForm.addEventListener("submit", (event) => {
  event.preventDefault();
  const name = deviceNameInput.value.trim();

  if (!name) {
    setMessage("Enter a name for this demo device.", true);
    deviceNameInput.focus();
    return;
  }

  const existingDevice = readStoredValue(STORAGE_KEYS.device);
  const device = {
    id: existingDevice?.id || createDeviceId(),
    name,
  };

  if (saveValue(STORAGE_KEYS.device, device)) {
    renderDevice(device);
    setMessage("Device registered in this browser. You can now request its location.");
  }
});

locateButton.addEventListener("click", () => {
  if (!navigator.geolocation) {
    setMessage("This browser does not support location access.", true);
    return;
  }

  locateButton.disabled = true;
  setMessage("Waiting for location permission and a position…");

  navigator.geolocation.getCurrentPosition(
    (position) => {
      const location = {
        latitude: position.coords.latitude,
        longitude: position.coords.longitude,
        recordedAt: new Date().toISOString(),
      };

      if (saveValue(STORAGE_KEYS.location, location)) {
        renderLocation(location);
        setMessage("Location saved in this browser. It is not being sent to a server.");
      }

      locateButton.disabled = false;
    },
    (error) => {
      const messages = {
        1: "Location permission was denied. Allow location access in your browser settings to try again.",
        2: "Your location is currently unavailable. Check your device's location settings and try again.",
        3: "The location request timed out. Please try again.",
      };

      setMessage(messages[error.code] || "The browser could not get your location. Please try again.", true);
      locateButton.disabled = false;
    },
    {
      enableHighAccuracy: true,
      maximumAge: 0,
      timeout: 15000,
    },
  );
});

loadSavedData();
