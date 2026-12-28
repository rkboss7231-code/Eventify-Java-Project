// ============================================================
// Eventify frontend — every action calls the Java API, which
// reads/writes MySQL. There are no prototype/fake actions:
// if the server is unreachable the UI says so honestly.
// API paths are relative so the same build works at
// http://localhost:8080/eventify/ and at the root of a
// deployed host (e.g. Render).
// ============================================================

let allEvents = [];
let activeCategory = "all";
let searchText = "";
let selectedEvent = null;

// ---------------- Helpers ----------------

function currentUser() {
    try {
        return JSON.parse(localStorage.getItem("eventifyUser"));
    } catch (e) {
        return null;
    }
}

function escapeHtml(value) {
    return String(value ?? "")
        .replaceAll("&", "&amp;")
        .replaceAll("<", "&lt;")
        .replaceAll(">", "&gt;")
        .replaceAll('"', "&quot;")
        .replaceAll("'", "&#39;");
}

function iconForCategory(category) {
    const icons = {
        "Technology": "🤖",
        "Business": "💼",
        "Music": "🎵",
        "Education": "🎓"
    };
    return icons[category] || "🎟️";
}

async function api(path, options = {}) {
    const response = await fetch(path, {
        headers: { "Content-Type": "application/json" },
        ...options
    });
    let data = null;
    try {
        data = await response.json();
    } catch (e) {
        // Non-JSON response (e.g. server error page)
    }
    if (!response.ok) {
        throw new Error((data && data.error) || ("Request failed (" + response.status + ")"));
    }
    return data;
}

let toastTimer = null;
function showToast(message, isError = false) {
    const toast = document.getElementById("toast");
    toast.innerText = message;
    toast.className = "show" + (isError ? " error" : "");
    clearTimeout(toastTimer);
    toastTimer = setTimeout(() => { toast.className = ""; }, 3600);
}

function showModal() {
    document.getElementById("modal").hidden = false;
}

function closeModal() {
    document.getElementById("modal").hidden = true;
}

document.getElementById("modal").addEventListener("click", function (e) {
    if (e.target === this) closeModal();
});

function scrollToEvents() {
    document.getElementById("events").scrollIntoView({ behavior: "smooth" });
}

function setBusy(button, busy, busyText) {
    if (!button) return;
    if (busy) {
        button.dataset.label = button.innerText;
        button.innerText = busyText;
        button.disabled = true;
    } else {
        button.innerText = button.dataset.label || button.innerText;
        button.disabled = false;
    }
}

function formError(message) {
    const box = document.getElementById("formError");
    if (box) {
        box.innerText = message;
        box.classList.add("show");
    } else {
        showToast(message, true);
    }
}

// ---------------- Events list (GET /events) ----------------

async function loadEvents() {
    const container = document.getElementById("eventContainer");
    container.innerHTML = '<div class="skeleton"><div></div><div></div><div></div></div>'.repeat(3);
    try {
        allEvents = await api("events");
        document.getElementById("eventStatus").hidden = true;
        renderEvents();
        renderHeroStats();
    } catch (error) {
        allEvents = [];
        const banner = document.getElementById("eventStatus");
        banner.hidden = false;
        banner.innerHTML = "Could not load events from the server. "
            + "Check that the app and database are running, then "
            + '<button class="btn btn-sm btn-outline" onclick="loadEvents()">Retry</button>';
        container.innerHTML = "";
        renderHeroStats();
    }
}

function visibleEvents() {
    return allEvents.filter(event => {
        const inCategory = activeCategory === "all" || event.category === activeCategory;
        const haystack = (event.title + " " + event.venue + " " + event.category).toLowerCase();
        return inCategory && haystack.includes(searchText.toLowerCase());
    });
}

function renderEvents() {
    const container = document.getElementById("eventContainer");
    const list = visibleEvents();

    if (list.length === 0) {
        container.innerHTML = `
            <div class="empty-state">
                <h3>No events found</h3>
                <p>${allEvents.length === 0
                    ? "There are no events in the database yet. Organizers can create the first one."
                    : "Try a different category or search term."}</p>
            </div>`;
        return;
    }

    container.innerHTML = list.map(event => {
        const seatsLeft = Math.max(0, (event.capacity ?? 100) - (event.bookedCount ?? 0));
        const soldOut = seatsLeft <= 0;
        const bookable = !soldOut && event.status !== "rejected" && event.status !== "cancelled";
        const seatsClass = soldOut ? "seats out" : (seatsLeft <= 10 ? "seats low" : "seats");
        const seatsText = soldOut
            ? "Sold out"
            : seatsLeft + " of " + (event.capacity ?? 100) + " seats left";
        return `
        <article class="event-card">
            <div class="event-card-top">
                <div class="event-icon">${iconForCategory(event.category)}</div>
                <span class="status ${escapeHtml(event.status)}">${escapeHtml(event.status)}</span>
            </div>
            <div class="event-body">
                <span class="pill">${escapeHtml(event.category)}</span>
                <h3>${escapeHtml(event.title)}</h3>
                <div class="event-meta">
                    <span>📅 ${escapeHtml(event.date)} · ⏰ ${escapeHtml(event.time)}</span>
                    <span>📍 ${escapeHtml(event.venue)}</span>
                </div>
                <p class="${seatsClass}">${seatsText}</p>
                <div class="event-footer">
                    <span class="price">₹${escapeHtml(event.price)} <small>/ ticket</small></span>
                    <button class="btn btn-primary btn-sm" ${bookable ? "" : "disabled"}
                            onclick="buyTicket(${event.id})">
                        ${soldOut ? "Sold out" : "Book ticket"}
                    </button>
                </div>
            </div>
        </article>`;
    }).join("");
}

function renderHeroStats() {
    const seats = allEvents.reduce(
        (sum, e) => sum + Math.max(0, (e.capacity ?? 100) - (e.bookedCount ?? 0)), 0);
    const categories = new Set(allEvents.map(e => e.category)).size;
    document.getElementById("statEvents").innerText = allEvents.length;
    document.getElementById("statSeats").innerText = seats;
    document.getElementById("statCategories").innerText = categories;

    const next = allEvents.find(e => e.status === "approved") || allEvents[0];
    if (next) {
        document.getElementById("heroNextTitle").innerText = next.title;
        document.getElementById("heroNextMeta").innerText =
            next.date + " · " + next.time + " · " + next.venue;
        document.getElementById("heroNextCategory").innerText = next.category;
        document.getElementById("heroNextPrice").innerText = "₹" + next.price;
    } else {
        document.getElementById("heroNextTitle").innerText = "No events yet";
        document.getElementById("heroNextMeta").innerText =
            "Events created by organizers will appear here.";
        document.getElementById("heroNextPrice").innerText = "";
    }
}

function filterEvents(category, button) {
    activeCategory = category;
    document.querySelectorAll(".filter").forEach(btn => btn.classList.remove("active"));
    button.classList.add("active");
    renderEvents();
}

function searchEvents(value) {
    searchText = value.trim();
    renderEvents();
}

// ---------------- Auth (POST /login, POST /register) ----------------

function openLogin() {
    document.getElementById("modalContent").innerHTML = `
        <h2>Welcome back</h2>
        <p class="modal-subtitle">Log in to book tickets and see your dashboard.</p>
        <div class="form-error" id="formError"></div>
        <form onsubmit="login(event)">
            <div class="form-group">
                <label for="loginEmail">Email</label>
                <input type="email" id="loginEmail" placeholder="you@example.com" required autocomplete="email">
            </div>
            <div class="form-group">
                <label for="loginPassword">Password</label>
                <input type="password" id="loginPassword" placeholder="Your password" required autocomplete="current-password">
            </div>
            <button class="btn btn-primary btn-block" id="loginBtn" type="submit">Log in</button>
        </form>
        <p class="form-switch">New to Eventify?
            <button type="button" onclick="openRegister()">Create an account</button>
        </p>`;
    showModal();
}

// Same rule as the server: a real email format with a real domain.
// The server additionally checks that the domain can receive mail,
// so fake addresses are rejected even if this check is bypassed.
function isValidEmail(email) {
    return /^[A-Za-z0-9!#$%&'*+/=?^_`{|}~-]+(\.[A-Za-z0-9!#$%&'*+/=?^_`{|}~-]+)*@[A-Za-z0-9]([A-Za-z0-9-]*[A-Za-z0-9])?(\.[A-Za-z0-9]([A-Za-z0-9-]*[A-Za-z0-9])?)*\.[A-Za-z]{2,}$/
        .test(String(email || "").trim().toLowerCase());
}

async function login(event) {
    event.preventDefault();
    const email = document.getElementById("loginEmail").value.trim();
    const password = document.getElementById("loginPassword").value;
    const button = document.getElementById("loginBtn");
    if (!isValidEmail(email)) {
        formError("Please enter a valid email address.");
        return;
    }
    setBusy(button, true, "Logging in…");
    try {
        const data = await api("login", {
            method: "POST",
            body: JSON.stringify({ email, password })
        });
        localStorage.setItem("eventifyUser", JSON.stringify(data.user));
        closeModal();
        showToast("Welcome, " + data.user.name + "!");
        renderNav();
        renderDashboard();
        document.getElementById("dashboard").scrollIntoView({ behavior: "smooth" });
    } catch (error) {
        formError(error.message);
    } finally {
        setBusy(button, false);
    }
}

function openRegister() {
    document.getElementById("modalContent").innerHTML = `
        <h2>Create your account</h2>
        <p class="modal-subtitle">Attendees book tickets; organizers publish events.</p>
        <div class="form-error" id="formError"></div>
        <form onsubmit="registerUser(event)">
            <div class="form-group">
                <label for="regName">Full name</label>
                <input type="text" id="regName" placeholder="Your name" required autocomplete="name">
            </div>
            <div class="form-group">
                <label for="regEmail">Email</label>
                <input type="email" id="regEmail" placeholder="you@example.com" required autocomplete="email">
            </div>
            <div class="form-group">
                <label for="regOtp">Email OTP</label>
                <div style="display:flex;gap:8px">
                    <input type="text" id="regOtp" placeholder="6-digit code" inputmode="numeric"
                           maxlength="6" required autocomplete="one-time-code" style="flex:1">
                    <button type="button" class="btn" id="sendOtpBtn" onclick="sendOtp()">Send OTP</button>
                </div>
                <small>We email a code to verify this address really belongs to you.</small>
            </div>
            <div class="form-group">
                <label for="regRole">I am joining as</label>
                <select id="regRole">
                    <option value="attendee">Attendee — book tickets</option>
                    <option value="organizer">Organizer — create events</option>
                </select>
            </div>
            <div class="form-group">
                <label for="regPassword">Password</label>
                <input type="password" id="regPassword" placeholder="At least 6 characters"
                       required minlength="6" autocomplete="new-password">
            </div>
            <button class="btn btn-primary btn-block" id="registerBtn" type="submit">Create account</button>
        </form>
        <p class="form-switch">Already have an account?
            <button type="button" onclick="openLogin()">Log in</button>
        </p>`;
    showModal();
}

async function sendOtp() {
    const email = document.getElementById("regEmail").value.trim().toLowerCase();
    const button = document.getElementById("sendOtpBtn");
    if (!isValidEmail(email)) {
        formError("Please enter a real, valid email address first.");
        return;
    }
    setBusy(button, true, "Sending…");
    try {
        await api("register/send-otp", {
            method: "POST",
            body: JSON.stringify({ email })
        });
        showToast("OTP sent to " + email);
        let wait = 60;
        button.disabled = true;
        button.textContent = "Resend in " + wait + "s";
        const timer = setInterval(() => {
            wait -= 1;
            if (wait <= 0) {
                clearInterval(timer);
                button.disabled = false;
                button.textContent = "Send OTP";
            } else {
                button.textContent = "Resend in " + wait + "s";
            }
        }, 1000);
    } catch (error) {
        formError(error.message);
        setBusy(button, false);
    }
}

async function registerUser(event) {
    event.preventDefault();
    const button = document.getElementById("registerBtn");
    const regEmail = document.getElementById("regEmail").value.trim().toLowerCase();
    if (!isValidEmail(regEmail)) {
        formError("Please enter a real, valid email address. Fake or temporary emails are not allowed.");
        return;
    }
    const otp = document.getElementById("regOtp").value.trim();
    if (!/^\d{6}$/.test(otp)) {
        formError("Please enter the 6-digit OTP sent to your email.");
        return;
    }
    setBusy(button, true, "Creating account…");
    try {
        const data = await api("register", {
            method: "POST",
            body: JSON.stringify({
                name: document.getElementById("regName").value.trim(),
                email: regEmail,
                password: document.getElementById("regPassword").value,
                role: document.getElementById("regRole").value,
                otp
            })
        });
        localStorage.setItem("eventifyUser", JSON.stringify(data.user));
        closeModal();
        showToast("Account created. Welcome, " + data.user.name + "!");
        renderNav();
        renderDashboard();
    } catch (error) {
        formError(error.message);
    } finally {
        setBusy(button, false);
    }
}

function logout() {
    localStorage.removeItem("eventifyUser");
    showToast("Logged out.");
    renderNav();
    renderDashboard();
}

function renderNav() {
    const user = currentUser();
    const nav = document.getElementById("navActions");
    if (user) {
        nav.innerHTML = `
            <span class="nav-user">${escapeHtml(user.name)} · ${escapeHtml(user.role)}</span>
            <button class="btn btn-outline" onclick="logout()">Log out</button>`;
    } else {
        nav.innerHTML = `
            <button class="btn btn-ghost" onclick="openLogin()">Log in</button>
            <button class="btn btn-primary" onclick="openRegister()">Get started</button>`;
    }
}

// ---------------- Booking (POST /bookings) ----------------

function buyTicket(eventId) {
    selectedEvent = allEvents.find(e => e.id === eventId);
    if (!selectedEvent) {
        showToast("Event not found. Please refresh.", true);
        return;
    }
    const user = currentUser();
    const seatsLeft = Math.max(0, (selectedEvent.capacity ?? 100) - (selectedEvent.bookedCount ?? 0));
    document.getElementById("modalContent").innerHTML = `
        <h2>🎟️ ${escapeHtml(selectedEvent.title)}</h2>
        <p class="modal-subtitle">${escapeHtml(selectedEvent.date)} · ${escapeHtml(selectedEvent.time)}
            · ${escapeHtml(selectedEvent.venue)}</p>
        <div class="form-error" id="formError"></div>
        <form onsubmit="purchaseTicket(event)">
            <div class="form-group">
                <label for="attendeeName">Attendee name</label>
                <input type="text" id="attendeeName" required
                       value="${user ? escapeHtml(user.name) : ""}" placeholder="Your name">
            </div>
            <div class="form-group">
                <label>Ticket</label>
                <input type="text" readonly
                       value="Regular — ₹${escapeHtml(selectedEvent.price)} (${seatsLeft} seats left)">
            </div>
            <button class="btn btn-primary btn-block" id="bookBtn" type="submit">
                Confirm booking
            </button>
        </form>
        <p class="form-switch">No payment gateway in this project — confirming
            saves your booking to the database.</p>`;
    showModal();
}

async function purchaseTicket(event) {
    event.preventDefault();
    const user = currentUser();
    if (!user || !user.id) {
        formError("Please log in first to book a ticket.");
        setTimeout(openLogin, 900);
        return;
    }
    const button = document.getElementById("bookBtn");
    setBusy(button, true, "Booking…");
    try {
        const data = await api("bookings", {
            method: "POST",
            body: JSON.stringify({ userId: user.id, eventId: selectedEvent.id })
        });
        closeModal();
        showToast("Ticket booked! Booking ID: " + data.booking.id);
        await loadEvents();
        renderDashboard();
    } catch (error) {
        formError(error.message);
    } finally {
        setBusy(button, false);
    }
}

// ---------------- Create event (POST /events) ----------------

function openCreateEvent() {
    const user = currentUser();
    if (!user) {
        showToast("Log in as an organizer to create an event.");
        openLogin();
        return;
    }
    if (user.role !== "organizer" && user.role !== "admin") {
        showToast("Only organizers and admins can create events.", true);
        return;
    }
    document.getElementById("modalContent").innerHTML = `
        <h2>Create a new event</h2>
        <p class="modal-subtitle">It will be saved to the database
            ${user.role === "admin" ? "and go live immediately." : "and wait for admin approval."}</p>
        <div class="form-error" id="formError"></div>
        <form onsubmit="createEvent(event)">
            <div class="form-group">
                <label for="eventTitle">Event title</label>
                <input type="text" id="eventTitle" required placeholder="e.g. Java Developer Meetup">
            </div>
            <div class="form-row">
                <div class="form-group">
                    <label for="eventCategory">Category</label>
                    <select id="eventCategory">
                        <option>Technology</option>
                        <option>Business</option>
                        <option>Music</option>
                        <option>Education</option>
                        <option>Other</option>
                    </select>
                </div>
                <div class="form-group">
                    <label for="eventCapacity">Capacity (seats)</label>
                    <input type="number" id="eventCapacity" value="100" min="1" required>
                </div>
            </div>
            <div class="form-row">
                <div class="form-group">
                    <label for="eventDate">Date</label>
                    <input type="date" id="eventDate" required>
                </div>
                <div class="form-group">
                    <label for="eventTime">Time</label>
                    <input type="time" id="eventTime" required>
                </div>
            </div>
            <div class="form-group">
                <label for="eventVenue">Venue</label>
                <input type="text" id="eventVenue" required placeholder="e.g. City Auditorium, Delhi">
            </div>
            <div class="form-group">
                <label for="eventPrice">Ticket price (₹)</label>
                <input type="number" id="eventPrice" min="0" step="1" required placeholder="499">
            </div>
            <button class="btn btn-primary btn-block" id="createBtn" type="submit">Publish event</button>
        </form>`;
    showModal();
}

async function createEvent(event) {
    event.preventDefault();
    const user = currentUser();
    const button = document.getElementById("createBtn");
    setBusy(button, true, "Publishing…");
    try {
        const data = await api("events", {
            method: "POST",
            body: JSON.stringify({
                title: document.getElementById("eventTitle").value.trim(),
                category: document.getElementById("eventCategory").value,
                date: document.getElementById("eventDate").value,
                time: document.getElementById("eventTime").value,
                venue: document.getElementById("eventVenue").value.trim(),
                price: Number(document.getElementById("eventPrice").value),
                capacity: Number(document.getElementById("eventCapacity").value),
                organizerId: user.id,
                role: user.role
            })
        });
        closeModal();
        showToast(data.event.status === "approved"
            ? "Event created and live!"
            : "Event submitted for admin approval.");
        await loadEvents();
        renderDashboard();
    } catch (error) {
        formError(error.message);
    } finally {
        setBusy(button, false);
    }
}

// ---------------- Dashboard (real data per role) ----------------

function initials(name) {
    return (name || "?").split(" ").map(p => p[0]).slice(0, 2).join("").toUpperCase();
}

async function renderDashboard() {
    const root = document.getElementById("dashboardRoot");
    const user = currentUser();

    if (!user) {
        root.innerHTML = `
            <div class="dashboard-shell login-prompt">
                <h3>Log in to open your dashboard</h3>
                <p>Admins approve events, organizers manage their events,
                   and attendees see their bookings — all live from the database.</p>
                <button class="btn btn-primary" onclick="openLogin()">Log in</button>
                <button class="btn btn-outline" onclick="openRegister()">Create account</button>
                <div>
                    <p class="demo-logins"><strong>Demo logins</strong><br>
                    admin@eventify.com / admin123<br>
                    organizer@eventify.com / org123<br>
                    attendee@eventify.com / att123</p>
                </div>
            </div>`;
        return;
    }

    root.innerHTML = `
        <div class="dashboard-shell">
            <div class="dashboard-head">
                <div class="profile">
                    <div class="avatar">${escapeHtml(initials(user.name))}</div>
                    <div>
                        <strong>${escapeHtml(user.name)}</strong><br>
                        <small>${escapeHtml(user.role)} · ${escapeHtml(user.email)}</small>
                    </div>
                </div>
                <div class="row-actions">
                    ${(user.role === "organizer" || user.role === "admin")
                        ? '<button class="btn btn-primary" onclick="openCreateEvent()">+ Create event</button>' : ""}
                    <button class="btn btn-outline" onclick="renderDashboard()">Refresh</button>
                </div>
            </div>
            <div id="dashboardBody"><p class="section-note">Loading your data…</p></div>
        </div>`;

    const body = document.getElementById("dashboardBody");
    try {
        if (user.role === "admin") await renderAdmin(body, user);
        else if (user.role === "organizer") await renderOrganizer(body, user);
        else await renderAttendee(body, user);
    } catch (error) {
        body.innerHTML = `<div class="empty-state"><h3>Could not load dashboard</h3>
            <p>${escapeHtml(error.message)}</p></div>`;
    }
}

function statCard(value, label) {
    return `<div class="stat-card"><h3>${escapeHtml(value)}</h3><p>${escapeHtml(label)}</p></div>`;
}

async function renderAdmin(body, user) {
    const [users, events] = await Promise.all([
        api("users?role=admin"),
        api("events")
    ]);
    const pending = events.filter(e => e.status === "pending");
    const tickets = events.reduce((sum, e) => sum + (e.bookedCount ?? 0), 0);

    body.innerHTML = `
        <div class="stats-grid">
            ${statCard(users.length, "Registered users")}
            ${statCard(events.length, "Total events")}
            ${statCard(pending.length, "Pending approvals")}
            ${statCard(tickets, "Tickets booked")}
        </div>
        <div class="panel">
            <div class="panel-header"><h3>Pending event approvals</h3></div>
            ${pending.length === 0
                ? '<p class="section-note">No events are waiting for approval.</p>'
                : pending.map(e => `
                    <div class="list-row">
                        <div>
                            <strong>${escapeHtml(e.title)}</strong>
                            <small>${escapeHtml(e.date)} · ${escapeHtml(e.venue)} · ₹${escapeHtml(e.price)}</small>
                        </div>
                        <div class="row-actions">
                            <button class="btn btn-sm btn-approve"
                                    onclick="setEventStatus(${e.id}, 'approved', this)">Approve</button>
                            <button class="btn btn-sm btn-reject"
                                    onclick="setEventStatus(${e.id}, 'rejected', this)">Reject</button>
                        </div>
                    </div>`).join("")}
        </div>
        <div class="panel">
            <div class="panel-header"><h3>Registered users</h3></div>
            <div class="table-wrap"><table>
                <thead><tr><th>Name</th><th>Email</th><th>Role</th></tr></thead>
                <tbody>${users.map(u => `
                    <tr><td>${escapeHtml(u.name)}</td><td>${escapeHtml(u.email)}</td>
                    <td><span class="pill">${escapeHtml(u.role)}</span></td></tr>`).join("")}
                </tbody>
            </table></div>
        </div>`;
}

async function setEventStatus(eventId, status, button) {
    const user = currentUser();
    setBusy(button, true, "Saving…");
    try {
        await api("events/status", {
            method: "POST",
            body: JSON.stringify({ eventId, status, role: user.role })
        });
        showToast("Event " + status + ".");
        await loadEvents();
        renderDashboard();
    } catch (error) {
        showToast(error.message, true);
        setBusy(button, false);
    }
}

async function renderOrganizer(body, user) {
    const mine = await api("events?organizerId=" + user.id);
    const attendees = mine.reduce((sum, e) => sum + (e.bookedCount ?? 0), 0);
    const revenue = mine.reduce((sum, e) => sum + (e.bookedCount ?? 0) * e.price, 0);

    body.innerHTML = `
        <div class="stats-grid">
            ${statCard(mine.length, "My events")}
            ${statCard(attendees, "Tickets booked")}
            ${statCard("₹" + revenue.toLocaleString("en-IN"), "Ticket revenue")}
            ${statCard(mine.filter(e => e.status === "pending").length, "Pending approval")}
        </div>
        <div class="panel">
            <div class="panel-header"><h3>My events</h3></div>
            ${mine.length === 0
                ? '<p class="section-note">You have not created any events yet. Use “Create event” above.</p>'
                : `<div class="table-wrap"><table>
                    <thead><tr><th>Event</th><th>Date</th><th>Booked</th><th>Price</th><th>Status</th></tr></thead>
                    <tbody>${mine.map(e => `
                        <tr>
                            <td><strong>${escapeHtml(e.title)}</strong><br>
                                <small>${escapeHtml(e.venue)}</small></td>
                            <td>${escapeHtml(e.date)}</td>
                            <td>${e.bookedCount ?? 0} / ${e.capacity ?? 100}</td>
                            <td>₹${escapeHtml(e.price)}</td>
                            <td><span class="status ${escapeHtml(e.status)}">${escapeHtml(e.status)}</span></td>
                        </tr>`).join("")}
                    </tbody></table></div>`}
        </div>`;
}

async function renderAttendee(body, user) {
    const bookings = await api("bookings?userId=" + user.id);
    body.innerHTML = `
        <div class="stats-grid">
            ${statCard(bookings.length, "My bookings")}
            ${statCard(allEvents.length, "Events available")}
        </div>
        <div class="panel">
            <div class="panel-header"><h3>My bookings</h3>
                <button class="btn btn-outline btn-sm" onclick="scrollToEvents()">Book another</button>
            </div>
            ${bookings.length === 0
                ? '<p class="section-note">No bookings yet. Pick an event above and book your first ticket.</p>'
                : bookings.map(b => `
                    <div class="list-row">
                        <div>
                            <strong>${escapeHtml(b.eventTitle || ("Event #" + b.eventId))}</strong>
                            <small>${escapeHtml(b.eventDate || "")} · Booking ID ${b.id}</small>
                        </div>
                        <span class="status ${escapeHtml(b.status)}">${escapeHtml(b.status)}</span>
                    </div>`).join("")}
        </div>`;
}

// ---------------- Init ----------------

renderNav();
loadEvents();
renderDashboard();
