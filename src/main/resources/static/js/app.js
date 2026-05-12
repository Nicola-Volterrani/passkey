
function getContextPath() {
    const meta = document.querySelector('meta[name="_context_path"]');
    if (!meta) return '';
    let path = meta.getAttribute('content') || '';
    if (path.endsWith('/')) path = path.slice(0, -1);
    return path;
}

function escapeHtml(str) {
    if (str == null) return '';
    return String(str)
        .replace(/&/g, '&amp;')
        .replace(/</g, '&lt;')
        .replace(/>/g, '&gt;')
        .replace(/"/g, '&quot;')
        .replace(/'/g, '&#039;');
}

function getCsrfHeaders() {
    const token = document.querySelector('meta[name="_csrf"]')?.getAttribute('content');
    const header = document.querySelector('meta[name="_csrf_header"]')?.getAttribute('content');
    if (token && header) {
        return { [header]: token };
    }
    return {};
}

async function getErrorMessage(response) {
    const text = await response.text();
    try {
        const json = JSON.parse(text);
        return json.error || json.message || text;
    } catch (e) {
        return text;
    }
}

function base64UrlToArrayBuffer(base64Url) {
    const padding = '='.repeat((4 - (base64Url.length % 4)) % 4);
    const base64 = (base64Url + padding).replace(/-/g, '+').replace(/_/g, '/');
    const binaryString = atob(base64);
    const bytes = new Uint8Array(binaryString.length);
    for (let i = 0; i < binaryString.length; i++) {
        bytes[i] = binaryString.charCodeAt(i);
    }
    return bytes.buffer;
}

function arrayBufferToBase64Url(buffer) {
    const bytes = new Uint8Array(buffer);
    let binary = '';
    bytes.forEach(b => binary += String.fromCharCode(b));
    return btoa(binary).replace(/\+/g, '-').replace(/\//g, '_').replace(/=+$/, '');
}

function initNotifications() {
    const alerts = document.querySelectorAll('.alert-sticky');
    if (alerts.length === 0) return;

    alerts.forEach((alert, index) => {
        const delay = index * 200;

        const timeout = setTimeout(() => {
            closeAlert(alert);
        }, delay + 6000);

        const closeBtn = alert.querySelector('.alert-close');
        if (closeBtn) {
            closeBtn.addEventListener('click', () => {
                clearTimeout(timeout);
                closeAlert(alert);
            });
        }
    });
}

function closeAlert(alert) {
    alert.classList.add('fade-out');
    setTimeout(() => {
        alert.remove();
    }, 400);
}

function setupToggle(btnId, inputId) {
    const toggle = document.getElementById(btnId);
    const input = document.getElementById(inputId);

    if (toggle && input) {
        toggle.addEventListener('click', function () {
            const showPassword = input.getAttribute('type') === 'password';
            input.setAttribute('type', showPassword ? 'text' : 'password');

            const icon = this.querySelector('i');
            if (icon) {
                icon.classList.toggle('fa-eye');
                icon.classList.toggle('fa-eye-slash');
            }

            this.setAttribute('aria-pressed', showPassword ? 'true' : 'false');
            this.setAttribute('aria-label', showPassword ? 'Nascondi password' : 'Mostra password');
        });
    }
}

function initPasswordToggles() {
    setupToggle('togglePassword', 'password');
    setupToggle('toggleCurrentPassword', 'currentPassword');
    setupToggle('toggleNewPassword', 'newPassword');
    setupToggle('toggleConfirmPassword', 'confirmPassword');
}

function initMenuDropdown() {
     const menuContainer = document.querySelector('.menu-container');
     const menuButton = document.querySelector('.dropdown-btn');
     if (!menuContainer || !menuButton) return;

     menuButton.addEventListener('click', () => {
         menuContainer.classList.toggle('open');
     });
     document.addEventListener('click', (e) => {
         if (!menuContainer.contains(e.target)) {
             menuContainer.classList.remove('open');
         }
     });
 }

function initPasskeyLogin() {
    const btn = document.getElementById('passkey-login-btn');
    if (!btn) return;

    btn.addEventListener('click', async () => {
        try {
            const username = document.getElementById('passkey-username').value.trim();
            if (!username) {
                document.getElementById('passkey-username').reportValidity();
                return;
            }

            document.querySelectorAll('.card .alert').forEach(e => e.remove());

            const startResponse = await fetch(getContextPath() + '/start-authentication', {
                method: 'POST',
                headers: { 'Content-Type': 'application/x-www-form-urlencoded', ...getCsrfHeaders() },
                body: `username=${encodeURIComponent(username)}`
            });

            if (!startResponse.ok) {
                const error = await startResponse.text();
                throw new Error(escapeHtml(error));
            }

            const options = await startResponse.json();

            if (!options.allowCredentials || options.allowCredentials.length === 0) {
                throw new Error('No registered passkey found for this user.');
            }

            const publicKey = {
                ...options,
                challenge: base64UrlToArrayBuffer(options.challenge),
                allowCredentials: options.allowCredentials.map(cred => ({
                    ...cred,
                    id: base64UrlToArrayBuffer(cred.id),
                    transports: Array.isArray(cred.transports) ? cred.transports : []
                }))
            };

            const assertion = await navigator.credentials.get({ publicKey, mediation: 'optional' });

            const assertionData = {
                id: assertion.id,
                rawId: arrayBufferToBase64Url(assertion.rawId),
                response: {
                    authenticatorData: arrayBufferToBase64Url(assertion.response.authenticatorData),
                    clientDataJSON: arrayBufferToBase64Url(assertion.response.clientDataJSON),
                    signature: arrayBufferToBase64Url(assertion.response.signature),
                    userHandle: assertion.response.userHandle
                        ? arrayBufferToBase64Url(assertion.response.userHandle) : null
                },
                clientExtensionResults: assertion.getClientExtensionResults(),
                type: assertion.type
            };

            const finishResponse = await fetch(getContextPath() + '/finish-authentication', {
                method: 'POST',
                headers: { 'Content-Type': 'application/json', ...getCsrfHeaders() },
                body: JSON.stringify(assertionData)
            });

            if (!finishResponse.ok) {
                const error = await finishResponse.text();
                throw new Error(escapeHtml(error));
            }

            const result = await finishResponse.json();
            if (result.redirect) {
                window.location.href = getContextPath() + result.redirect;
            }

        } catch (error) {
            document.querySelectorAll('.card .alert').forEach(e => e.remove());
            const errorDiv = document.createElement('div');
            if (error.name === 'AbortError' || error.name === 'NotAllowedError') {
                errorDiv.className = 'alert alert-warning mt-2';
                errorDiv.textContent = "Authentication cancelled by user.";
            } else {
                errorDiv.className = 'alert alert-danger mt-2';
                errorDiv.textContent = escapeHtml(error.message);
            }
            document.querySelector('.card').prepend(errorDiv);
        }
    });
}

function initPasskeySignup() {
    const btn = document.getElementById('passkeyBtn');
    if (!btn) return;

    const isAuthenticatedFlow = btn.closest('.card') &&
        document.querySelector('[data-passkey-flow="authenticated"]');

    if (isAuthenticatedFlow) {
        initPasskeyRegistrationAuthenticated();
        return;
    }

    btn.addEventListener('click', async () => {
        const username = document.getElementById('passkey-username')?.value?.trim() || '';
        const fieldset = btn.closest('fieldset') || btn.closest('.card');

        fieldset.querySelectorAll('.alert').forEach(e => e.remove());

        if (!username) {
            const usernameInput = document.getElementById('passkey-username');
            usernameInput.focus();
            usernameInput.reportValidity();
            return;
        }

        try {
            const response = await fetch(getContextPath() + '/start-registration', {
                method: 'POST',
                headers: { 'Content-Type': 'application/x-www-form-urlencoded', ...getCsrfHeaders() },
                body: `username=${encodeURIComponent(username)}&firstname=&lastname=&email=&password=&displayName=${encodeURIComponent(username)}`
            });

            if (!response.ok) {
                const error = await getErrorMessage(response);
                const errorDiv = document.createElement('div');
                errorDiv.className = 'alert alert-danger mt-2';
                errorDiv.textContent = error;
                fieldset.appendChild(errorDiv);
                return;
            }

            const options = await response.json();
            const cred = await createPasskeyCredential(options);

            const registrationData = buildRegistrationData(cred);

            const finishResponse = await fetch(getContextPath() + '/finish-registration', {
                method: 'POST',
                headers: { 'Content-Type': 'application/json', ...getCsrfHeaders() },
                body: JSON.stringify(registrationData)
            });

            if (!finishResponse.ok) {
                const error = await getErrorMessage(finishResponse);
                const errorDiv = document.createElement('div');
                errorDiv.className = 'alert alert-danger mt-2';
                errorDiv.textContent = error;
                fieldset.appendChild(errorDiv);
                return;
            }

            window.location.href = getContextPath() + '/home';
        } catch (error) {
            if (error.name === 'AbortError' || error.name === 'NotAllowedError') {
                const warnDiv = document.createElement('div');
                warnDiv.className = 'alert alert-warning mt-2';
                warnDiv.textContent = "Registration cancelled by user.";
                fieldset.appendChild(warnDiv);
            } else {
                const errorDiv = document.createElement('div');
                errorDiv.className = 'alert alert-danger mt-2';
                errorDiv.textContent = escapeHtml(error.message);
                fieldset.appendChild(errorDiv);
            }
        }
    });
}

function initPasskeyRegistrationAuthenticated() {
    const btn = document.getElementById('passkeyBtn');
    if (!btn) return;

    btn.addEventListener('click', async () => {
        const card = btn.closest('.card');

        card.querySelectorAll('.alert').forEach(e => e.remove());

        try {
            const response = await fetch(getContextPath() + '/start-passkey-registration', {
                method: 'POST',
                headers: { 'Content-Type': 'application/x-www-form-urlencoded', ...getCsrfHeaders() }
            });

            if (!response.ok) {
                const error = await getErrorMessage(response);
                const errorDiv = document.createElement('div');
                errorDiv.className = 'alert alert-danger mt-2';
                errorDiv.textContent = error;
                card.insertBefore(errorDiv, btn);
                return;
            }

            const options = await response.json();
            const cred = await createPasskeyCredential(options);

            const registrationData = buildRegistrationData(cred);

            const finishResponse = await fetch(getContextPath() + '/finish-passkey-registration', {
                method: 'POST',
                headers: { 'Content-Type': 'application/json', ...getCsrfHeaders() },
                body: JSON.stringify(registrationData)
            });

            if (!finishResponse.ok) {
                const error = await getErrorMessage(finishResponse);
                const errorDiv = document.createElement('div');
                errorDiv.className = 'alert alert-danger mt-2';
                errorDiv.textContent = error;
                card.insertBefore(errorDiv, btn);
                return;
            }

            const successDiv = document.createElement('div');
            successDiv.className = 'alert alert-success mt-2';
            successDiv.textContent = 'Passkey registration completed!';
            card.insertBefore(successDiv, btn);

            setTimeout(() => {
                window.location.href = getContextPath() + '/home';
            }, 1500);
        } catch (error) {
            if (error.name === 'AbortError' || error.name === 'NotAllowedError') {
                const warnDiv = document.createElement('div');
                warnDiv.className = 'alert alert-warning mt-2';
                warnDiv.textContent = "Registration cancelled by user.";
                card.insertBefore(warnDiv, btn);
            } else {
                const errorDiv = document.createElement('div');
                errorDiv.className = 'alert alert-danger mt-2';
                errorDiv.textContent = escapeHtml(error.message);
                card.insertBefore(errorDiv, btn);
            }
        }
    });
}

async function createPasskeyCredential(options) {
    const publicKey = {
        ...options,
        challenge: base64UrlToArrayBuffer(options.challenge),
        user: {
            ...options.user,
            id: base64UrlToArrayBuffer(options.user.id)
        },
        authenticatorSelection: {
            residentKey: 'required',
            userVerification: 'preferred'
        }
    };

    return await navigator.credentials.create({ publicKey });
}

function buildRegistrationData(cred) {
    return {
        id: cred.id,
        rawId: arrayBufferToBase64Url(cred.rawId),
        response: {
            attestationObject: arrayBufferToBase64Url(cred.response.attestationObject),
            clientDataJSON: arrayBufferToBase64Url(cred.response.clientDataJSON)
        },
        type: cred.type,
        clientExtensionResults: {}
    };
}

document.addEventListener('DOMContentLoaded', () => {
     initNotifications();
     initPasswordToggles();
     initMenuDropdown();

     if (window.PublicKeyCredential) {
         initPasskeyLogin();
         initPasskeySignup();
     } else {
         document.querySelectorAll('#passkey-login-btn, #passkeyBtn').forEach(btn => {
             btn.disabled = true;
             btn.title = 'Passkeys are not supported in this browser';
         });
     }
 });
