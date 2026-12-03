// In-browser fake backend (localStorage) so the full UI works without Spring Boot.
// It mirrors the REST contract documented in README.md, including the business rules.
// Demo logins:  admin@ehealth.com / admin123   doctor1@ehealth.com / doctor123   patient@ehealth.com / patient123
const MockServer = (() => {
  const KEY = 'eh_mockdb_v3';
  const pad = n => String(n).padStart(2, '0');
  const ds = d => d.getFullYear() + '-' + pad(d.getMonth() + 1) + '-' + pad(d.getDate());
  const addDays = (d, n) => { const x = new Date(d); x.setDate(x.getDate() + n); return x; };
  const toMin = t => { const [h, m] = t.split(':').map(Number); return h * 60 + m; };
  const fromMin = n => pad(Math.floor(n / 60)) + ':' + pad(n % 60);
  const startOf = (date, t) => new Date(date + 'T' + t + ':00');
  const fail = msg => { throw new Error(msg); };

  function genSlots(db, doctorId, date, start, end, dur) {
    const out = [];
    let s = toMin(start);
    const e = toMin(end);
    while (s + dur <= e) {
      const clash = db.slots.some(x => x.doctorId === doctorId && x.date === date && toMin(x.startTime) < s + dur && toMin(x.endTime) > s);
      if (!clash) {
        const sl = { id: ++db.seq, doctorId, date, startTime: fromMin(s), endTime: fromMin(s + dur), booked: false };
        db.slots.push(sl); out.push(sl);
      }
      s += dur;
    }
    return out;
  }

  function seed() {
    const db = { seq: 100, users: [], plans: [], slots: [], appointments: [], subs: [] };
    const mk = o => { const x = Object.assign({ id: ++db.seq, active: true }, o); db.users.push(x); return x; };
    mk({ name: 'Administrator', email: 'admin@ehealth.com', password: 'admin123', role: 'ADMIN' });
    mk({ name: 'Rahul Verma', email: 'patient@ehealth.com', password: 'patient123', role: 'PATIENT', phone: '9876543210', gender: 'MALE', dob: '1999-05-14', address: 'Anantapur, Andhra Pradesh', bloodGroup: 'B+' });
    const docs = [
      ['Dr. Anita Sharma', 'doctor1@ehealth.com', 'Cardiology', 'MBBS, MD (Cardiology)', 12, 800, 'Experienced cardiologist focused on preventive heart care.'],
      ['Dr. Suresh Reddy', 'doctor2@ehealth.com', 'General Physician', 'MBBS, MD (General Medicine)', 9, 400, 'Family physician for everyday illnesses and health checkups.'],
      ['Dr. Meera Nair', 'doctor3@ehealth.com', 'Dermatology', 'MBBS, MD (Dermatology)', 7, 600, 'Skin, hair and nail specialist.'],
      ['Dr. Karthik Rao', 'doctor4@ehealth.com', 'Orthopedics', 'MBBS, MS (Orthopedics)', 15, 700, 'Joint, bone and sports-injury specialist.'],
      ['Dr. Priya Singh', 'doctor5@ehealth.com', 'Pediatrics', 'MBBS, DCH', 10, 500, 'Child health and vaccination specialist.']
    ];
    docs.forEach((d, i) => {
      const u = mk({ name: d[0], email: d[1], password: 'doctor123', role: 'DOCTOR', specialization: d[2], qualification: d[3], experienceYears: d[4], consultationFee: d[5], bio: d[6], clinicAddress: 'City Care Clinic, Main Road', phone: '90000000' + pad(i + 10) });
      for (let k = 0; k < 7; k++) {
        const date = ds(addDays(new Date(), k));
        genSlots(db, u.id, date, '10:00', '13:00', 30);
        genSlots(db, u.id, date, '16:00', '18:00', 30);
      }
    });
    [
      ['Starter Plan', 199, 15, 1, 'Try us out with a single consultation.'],
      ['Basic Plan', 499, 30, 3, 'Ideal for occasional consultations.'],
      ['Standard Plan', 749, 60, 6, 'A balanced plan for regular checkups.'],
      ['Premium Plan', 999, 90, 10, 'Best value for regular healthcare needs.'],
      ['Family Plus Plan', 1499, 180, 20, 'Plenty of consultations for the whole family.'],
      ['Annual Elite Plan', 2499, 365, 40, 'A full year of worry-free healthcare.']
    ].forEach(p => db.plans.push({ id: ++db.seq, name: p[0], price: p[1], validityDays: p[2], consultationLimit: p[3], description: p[4], active: true }));

    // ---- demo history so charts, tables and timelines look alive ----
    [['Anjali Rao', 'anjali@ehealth.com', '9876500001', 'FEMALE', '1995-03-02'], ['Imran Khan', 'imran@ehealth.com', '9876500002', 'MALE', '1988-11-21'],
     ['Sneha Patel', 'sneha@ehealth.com', '9876500003', 'FEMALE', '2001-07-09'], ['Vikram Singh', 'vikram@ehealth.com', '9876500004', 'MALE', '1979-01-30']]
      .forEach(e => mk({ name: e[0], email: e[1], password: 'patient123', role: 'PATIENT', phone: e[2], gender: e[3], dob: e[4], address: 'Anantapur, Andhra Pradesh', bloodGroup: 'O+' }));
    const pts = db.users.filter(u => u.role === 'PATIENT');
    const dcs = db.users.filter(u => u.role === 'DOCTOR');
    const addSub = (pt, plan, startOffset, remaining) => {
      const st = addDays(new Date(), startOffset);
      db.subs.push({ id: ++db.seq, patientId: pt.id, planId: plan.id, planName: plan.name, price: plan.price, status: 'ACTIVE', startDate: ds(st), endDate: ds(addDays(st, plan.validityDays)), totalConsultations: plan.consultationLimit, remaining });
    };
    addSub(pts[0], db.plans[1], -60, 1);                                   // demo patient: an EXPIRED Basic plan
    addSub(pts[1], db.plans[3], -6, 8);                                    // Premium
    addSub(pts[2], db.plans[1], -9, 1);                                    // Basic, 1 left
    addSub(pts[3], db.plans[2], -20, 4);                                   // Standard
    addSub(pts[4], db.plans[0], -3, 0);                                    // Starter, all used
    let seedN = 7;
    const rnd = n => { seedN = (seedN * 9301 + 49297) % 233280; return Math.floor(seedN / 233280 * n); };
    const reasons = ['Fever and cold', 'Routine checkup', 'Skin rash', 'Back pain', 'Follow-up visit', 'Headache', 'Child vaccination', 'Chest discomfort'];
    const times = [['10:00', '10:30'], ['10:30', '11:00'], ['11:00', '11:30'], ['11:30', '12:00'], ['16:00', '16:30'], ['16:30', '17:00']];
    for (let k = 14; k >= 1; k--) {
      const date = ds(addDays(new Date(), -k));
      const count = 1 + rnd(4);
      for (let j = 0; j < count; j++) {
        const d = dcs[rnd(dcs.length)], pt = pts[rnd(pts.length)], t = times[rnd(times.length)];
        if (db.slots.some(x => x.doctorId === d.id && x.date === date && x.startTime === t[0])) continue;
        const cancelled = rnd(5) === 0;
        const sl = { id: ++db.seq, doctorId: d.id, date, startTime: t[0], endTime: t[1], booked: !cancelled };
        db.slots.push(sl);
        db.appointments.push({ id: ++db.seq, patientId: pt.id, doctorId: d.id, slotId: sl.id, date, startTime: t[0], endTime: t[1], status: cancelled ? 'CANCELLED' : 'COMPLETED', reason: reasons[rnd(reasons.length)], createdAt: new Date().toISOString() });
      }
    }
    // today's schedule for doctor1, and one upcoming visit for the demo patient
    const book = (d, pt, date, start, status, reason) => {
      const sl = db.slots.find(x => x.doctorId === d.id && x.date === date && x.startTime === start && !x.booked);
      if (!sl) return;
      sl.booked = true;
      db.appointments.push({ id: ++db.seq, patientId: pt.id, doctorId: d.id, slotId: sl.id, date, startTime: sl.startTime, endTime: sl.endTime, status, reason, createdAt: new Date().toISOString() });
    };
    const todayS = ds(new Date()), tomorrowS = ds(addDays(new Date(), 1));
    book(dcs[0], pts[1], todayS, '10:00', 'CONFIRMED', 'Routine heart checkup');
    book(dcs[0], pts[2], todayS, '11:00', 'BOOKED', 'Chest discomfort');
    book(dcs[0], pts[3], todayS, '16:00', 'BOOKED', 'Follow-up visit');
    book(dcs[0], pts[0], tomorrowS, '10:30', 'CONFIRMED', 'Blood pressure review');
    return db;
  }

  function load() {
    try { const raw = localStorage.getItem(KEY); if (raw) return JSON.parse(raw); } catch (e) { /* ignore */ }
    const db = seed(); save(db); return db;
  }
  function save(db) { localStorage.setItem(KEY, JSON.stringify(db)); }

  const pub = u => { const c = Object.assign({}, u); delete c.password; return c; };
  const today = () => ds(new Date());
  const subView = s => s ? Object.assign({}, s, { status: (s.status === 'ACTIVE' && s.endDate < today()) ? 'EXPIRED' : s.status }) : null;
  const rawActiveSub = (db, pid) => db.subs.find(s => s.patientId === pid && s.status === 'ACTIVE' && s.endDate >= today());

  function apptView(db, a) {
    const p = db.users.find(u => u.id === a.patientId) || {};
    const d = db.users.find(u => u.id === a.doctorId) || {};
    return Object.assign({}, a, { patientName: p.name, patientPhone: p.phone, patientGender: p.gender, doctorName: d.name, specialization: d.specialization, consultationFee: d.consultationFee, clinicAddress: d.clinicAddress });
  }
  const sortAppts = (a, b) => (b.date + b.startTime).localeCompare(a.date + a.startTime);

  function releaseAppt(db, a) {
    a.status = 'CANCELLED';
    const slot = db.slots.find(s => s.id === a.slotId);
    if (slot) slot.booked = false;
    const sub = db.subs.find(s => s.patientId === a.patientId && s.status === 'ACTIVE');
    if (sub) sub.remaining = Math.min(sub.totalConsultations, sub.remaining + 1);
  }

  function changeStatus(db, a, status) {
    const allowed = { BOOKED: ['CONFIRMED', 'COMPLETED', 'CANCELLED'], CONFIRMED: ['COMPLETED', 'CANCELLED'] };
    if (!(allowed[a.status] || []).includes(status)) fail('Cannot change status from ' + a.status + ' to ' + status);
    if (status === 'CANCELLED') releaseAppt(db, a); else a.status = status;
  }

  async function handleInner(method, fullPath, body, token) {
    await new Promise(r => setTimeout(r, 120));
    const db = load();
    body = body || {};
    const url = new URL(fullPath, 'http://mock');
    const p = url.pathname.replace(/\/+$/, '') || '/';
    const q = Object.fromEntries(url.searchParams);

    const me = (() => { const m = /^mock\.(\d+)$/.exec(token || ''); return m ? db.users.find(u => u.id === Number(m[1])) : null; })();
    const need = role => { if (!me) fail('Please log in first'); if (me.role !== role) fail('Access denied'); if (!me.active) fail('Account is deactivated'); };
    const match = (m, pat) => {
      if (m !== method) return null;
      const a = pat.split('/'), b = p.split('/');
      if (a.length !== b.length) return null;
      const params = {};
      for (let i = 0; i < a.length; i++) {
        if (a[i].startsWith(':')) params[a[i].slice(1)] = decodeURIComponent(b[i]);
        else if (a[i] !== b[i]) return null;
      }
      return params;
    };
    let r;

    // ---------- Auth ----------
    if (match('POST', '/auth/register')) {
      if (!body.name || !body.email || !body.password) fail('Name, email and password are required');
      if (body.password.length < 6) fail('Password must be at least 6 characters');
      if (db.users.some(u => u.email.toLowerCase() === body.email.toLowerCase())) fail('Email is already registered');
      const u = { id: ++db.seq, active: true, role: 'PATIENT', name: body.name, email: body.email, password: body.password, phone: body.phone || '', gender: body.gender || '', dob: body.dob || '', address: '', bloodGroup: '' };
      db.users.push(u); save(db);
      return { message: 'Registered successfully' };
    }
    if (match('POST', '/auth/login')) {
      const u = db.users.find(x => x.email.toLowerCase() === String(body.email || '').toLowerCase() && x.password === body.password);
      if (!u) fail('Invalid email or password');
      if (!u.active) fail('Your account has been deactivated. Contact the administrator.');
      return { token: 'mock.' + u.id, user: { id: u.id, name: u.name, email: u.email, role: u.role } };
    }

    if (match('POST', '/auth/reset-password')) {
      const u = db.users.find(x => x.email.toLowerCase() === String(body.email || '').toLowerCase());
      if (!u || u.role === 'ADMIN' || !u.phone || u.phone !== String(body.phone || '').trim()) fail('Email and registered phone number do not match any account');
      if (!body.newPassword || body.newPassword.length < 6) fail('Password must be at least 6 characters');
      u.password = body.newPassword; save(db);
      return { message: 'Password updated. You can log in now.' };
    }

    // ---------- Public ----------
    if (match('GET', '/plans')) return db.plans.filter(x => x.active);
    if (match('GET', '/specializations')) return [...new Set(db.users.filter(u => u.role === 'DOCTOR' && u.active && !u.onLeave).map(u => u.specialization))].sort();

    // ---------- Doctors (patient-facing) ----------
    if (match('GET', '/doctors')) {
      need('PATIENT');
      const now = new Date();
      return db.users.filter(u => u.role === 'DOCTOR' && u.active && !u.onLeave)
        .filter(u => !q.specialization || u.specialization === q.specialization)
        .filter(u => !q.name || u.name.toLowerCase().includes(q.name.toLowerCase()))
        .map(u => Object.assign(pub(u), { availableSlots: db.slots.filter(s => s.doctorId === u.id && !s.booked && startOf(s.date, s.startTime) > now).length }));
    }
    if ((r = match('GET', '/doctors/:id'))) {
      need('PATIENT');
      const d = db.users.find(u => u.id === Number(r.id) && u.role === 'DOCTOR' && u.active);
      if (!d) fail('Doctor not found');
      return pub(d);
    }
    if ((r = match('GET', '/doctors/:id/slots'))) {
      need('PATIENT');
      const now = new Date();
      const dd = db.users.find(u => u.id === Number(r.id));
      if (dd && dd.onLeave) return [];
      return db.slots.filter(s => s.doctorId === Number(r.id) && (!q.date || s.date === q.date) && startOf(s.date, s.startTime) > now)
        .sort((a, b) => (a.date + a.startTime).localeCompare(b.date + b.startTime));
    }

    // ---------- Patient ----------
    if (match('GET', '/patient/profile')) { need('PATIENT'); return pub(me); }
    if (match('PUT', '/patient/profile')) {
      need('PATIENT');
      if (!body.name) fail('Name is required');
      ['name', 'phone', 'gender', 'dob', 'address', 'bloodGroup'].forEach(k => { if (body[k] !== undefined) me[k] = body[k]; });
      save(db);
      return pub(me);
    }
    if (match('GET', '/patient/subscription')) {
      need('PATIENT');
      const mine = db.subs.filter(s => s.patientId === me.id);
      return subView(mine[mine.length - 1] || null);
    }
    if (match('POST', '/patient/subscription')) {
      need('PATIENT');
      const plan = db.plans.find(x => x.id === Number(body.planId));
      if (!plan || !plan.active) fail('This plan is not available');
      const existing = rawActiveSub(db, me.id);
      if (existing && existing.remaining > 0) fail('You already have an active subscription with consultations remaining');
      if (existing) existing.status = 'EXPIRED';
      const s = { id: ++db.seq, patientId: me.id, planId: plan.id, planName: plan.name, price: plan.price, status: 'ACTIVE', startDate: today(), endDate: ds(addDays(new Date(), plan.validityDays)), totalConsultations: plan.consultationLimit, remaining: plan.consultationLimit };
      db.subs.push(s); save(db);
      return subView(s);
    }
    if (match('GET', '/patient/appointments')) {
      need('PATIENT');
      return db.appointments.filter(a => a.patientId === me.id).sort(sortAppts).map(a => apptView(db, a));
    }
    if (match('POST', '/patient/appointments')) {
      need('PATIENT');
      const slot = db.slots.find(s => s.id === Number(body.slotId));
      if (!slot) fail('Slot not found');
      const slotDoc = db.users.find(u => u.id === slot.doctorId);
      if (slotDoc && slotDoc.onLeave) fail('This doctor is currently on leave');
      if (slot.booked) fail('This slot has just been booked by someone else');
      if (startOf(slot.date, slot.startTime) <= new Date()) fail('Cannot book a slot in the past');
      const sub = rawActiveSub(db, me.id);
      if (!sub) fail('You need an active subscription to book. Please activate a plan first.');
      if (sub.remaining <= 0) fail('No consultations remaining in your plan');
      slot.booked = true; sub.remaining--;
      const a = { id: ++db.seq, patientId: me.id, doctorId: slot.doctorId, slotId: slot.id, date: slot.date, startTime: slot.startTime, endTime: slot.endTime, status: 'BOOKED', reason: body.reason || '', createdAt: new Date().toISOString() };
      db.appointments.push(a); save(db);
      return apptView(db, a);
    }
    if ((r = match('PUT', '/patient/appointments/:id/cancel'))) {
      need('PATIENT');
      const a = db.appointments.find(x => x.id === Number(r.id) && x.patientId === me.id);
      if (!a) fail('Appointment not found');
      if (a.status !== 'BOOKED' && a.status !== 'CONFIRMED') fail('Only booked or confirmed appointments can be cancelled');
      const hours = (startOf(a.date, a.startTime) - new Date()) / 3600000;
      if (hours < APP_CONFIG.CANCEL_BEFORE_HOURS) fail('Appointments can be cancelled only ' + APP_CONFIG.CANCEL_BEFORE_HOURS + ' hours before the slot time');
      releaseAppt(db, a); save(db);
      return apptView(db, a);
    }

    if ((r = match('PUT', '/patient/appointments/:id/reschedule'))) {
      need('PATIENT');
      const a = db.appointments.find(x => x.id === Number(r.id) && x.patientId === me.id);
      if (!a) fail('Appointment not found');
      if (a.status !== 'BOOKED' && a.status !== 'CONFIRMED') fail('Only booked or confirmed appointments can be rescheduled');
      const hours = (startOf(a.date, a.startTime) - new Date()) / 3600000;
      if (hours < APP_CONFIG.CANCEL_BEFORE_HOURS) fail('Appointments can be rescheduled only ' + APP_CONFIG.CANCEL_BEFORE_HOURS + ' hours before the slot time');
      const ns = db.slots.find(s => s.id === Number(body.slotId));
      if (!ns || ns.doctorId !== a.doctorId) fail('Please choose a slot of the same doctor');
      if (ns.id === a.slotId) fail('That is your current slot. Pick a different one.');
      if (ns.booked) fail('This slot has just been booked by someone else');
      if (startOf(ns.date, ns.startTime) <= new Date()) fail('Cannot reschedule to a past slot');
      const doc = db.users.find(u => u.id === a.doctorId);
      if (doc && doc.onLeave) fail('This doctor is currently on leave');
      const old = db.slots.find(s => s.id === a.slotId);
      if (old) old.booked = false;
      ns.booked = true;
      Object.assign(a, { slotId: ns.id, date: ns.date, startTime: ns.startTime, endTime: ns.endTime, status: 'BOOKED' });
      save(db);
      return apptView(db, a);
    }

    // ---------- Doctor ----------
    if (match('GET', '/doctor/profile')) { need('DOCTOR'); return pub(me); }
    if (match('PUT', '/doctor/profile')) {
      need('DOCTOR');
      if (!body.name || !body.specialization) fail('Name and specialization are required');
      ['name', 'phone', 'specialization', 'qualification', 'experienceYears', 'consultationFee', 'bio', 'clinicAddress'].forEach(k => { if (body[k] !== undefined) me[k] = body[k]; });
      save(db);
      return pub(me);
    }
    if (match('PUT', '/doctor/availability')) { need('DOCTOR'); me.onLeave = !body.available; save(db); return pub(me); }
    if ((r = match('PUT', '/doctor/appointments/:id/notes'))) {
      need('DOCTOR');
      const a = db.appointments.find(x => x.id === Number(r.id) && x.doctorId === me.id);
      if (!a) fail('Appointment not found');
      const notes = String(body.notes || '').trim();
      if (notes.length > 500) fail('Notes can be at most 500 characters');
      a.doctorNotes = notes; save(db);
      return apptView(db, a);
    }
    if (match('POST', '/doctor/slots/copy')) {
      need('DOCTOR');
      const src = db.slots.filter(s => s.doctorId === me.id && s.date === body.fromDate);
      if (!src.length) fail('There are no slots on the selected source date');
      let created = 0, skipped = 0;
      (body.toDates || []).forEach(d => {
        if (d < today()) { skipped += src.length; return; }
        src.forEach(s => { const c = genSlots(db, me.id, d, s.startTime, s.endTime, toMin(s.endTime) - toMin(s.startTime)); if (c.length) created++; else skipped++; });
      });
      if (!created) fail('Nothing copied: the target dates already have overlapping slots');
      save(db);
      return { created, skipped };
    }
    if (match('GET', '/doctor/slots')) {
      need('DOCTOR');
      return db.slots.filter(s => s.doctorId === me.id && s.date >= today()).sort((a, b) => (a.date + a.startTime).localeCompare(b.date + b.startTime));
    }
    if (match('POST', '/doctor/slots')) {
      need('DOCTOR');
      const { date, startTime, endTime } = body; const dur = Number(body.durationMinutes) || 30;
      if (!date || !startTime || !endTime) fail('Date, start time and end time are required');
      if (date < today()) fail('Cannot add slots in the past');
      if (toMin(endTime) <= toMin(startTime)) fail('End time must be after start time');
      if (toMin(endTime) - toMin(startTime) < dur) fail('Time range is shorter than the slot duration');
      const created = genSlots(db, me.id, date, startTime, endTime, dur);
      if (!created.length) fail('These slots overlap with existing slots');
      save(db);
      return created;
    }
    if ((r = match('DELETE', '/doctor/slots/:id'))) {
      need('DOCTOR');
      const s = db.slots.find(x => x.id === Number(r.id) && x.doctorId === me.id);
      if (!s) fail('Slot not found');
      if (s.booked) fail('A booked slot cannot be deleted. Cancel the appointment first.');
      db.slots = db.slots.filter(x => x.id !== s.id); save(db);
      return { message: 'Slot deleted' };
    }
    if (match('GET', '/doctor/appointments')) {
      need('DOCTOR');
      return db.appointments.filter(a => a.doctorId === me.id).sort(sortAppts).map(a => apptView(db, a));
    }
    if ((r = match('PUT', '/doctor/appointments/:id/status'))) {
      need('DOCTOR');
      const a = db.appointments.find(x => x.id === Number(r.id) && x.doctorId === me.id);
      if (!a) fail('Appointment not found');
      changeStatus(db, a, body.status); save(db);
      return apptView(db, a);
    }

    // ---------- Admin ----------
    if (match('GET', '/admin/stats')) {
      need('ADMIN');
      const byStatus = {};
      db.appointments.forEach(a => { byStatus[a.status] = (byStatus[a.status] || 0) + 1; });
      return {
        patients: db.users.filter(u => u.role === 'PATIENT').length,
        doctors: db.users.filter(u => u.role === 'DOCTOR').length,
        appointments: db.appointments.length,
        activeSubscriptions: db.subs.map(subView).filter(s => s.status === 'ACTIVE').length,
        plans: db.plans.length,
        byStatus
      };
    }
    if (match('GET', '/admin/reports')) {
      need('ADMIN');
      const valid = db.appointments.filter(a => a.status !== 'CANCELLED');
      const perDay = [];
      for (let i = 13; i >= 0; i--) { const d = ds(addDays(new Date(), -i)); perDay.push({ date: d, count: valid.filter(a => a.date === d).length }); }
      const spec = {};
      valid.forEach(a => { const d = db.users.find(u => u.id === a.doctorId); if (d) spec[d.specialization] = (spec[d.specialization] || 0) + 1; });
      const bySpecialization = Object.keys(spec).map(k => ({ name: k, count: spec[k] })).sort((x, y) => y.count - x.count).slice(0, 6);
      return { perDay, bySpecialization };
    }
    if (match('GET', '/admin/subscriptions')) {
      need('ADMIN');
      return db.subs.map(subView).map(s => { const pt = db.users.find(u => u.id === s.patientId) || {}; return Object.assign({}, s, { patientName: pt.name, patientEmail: pt.email }); }).reverse();
    }
    for (const role of ['patient', 'doctor']) {
      const R = role.toUpperCase();
      if (match('GET', '/admin/' + role + 's')) { need('ADMIN'); return db.users.filter(u => u.role === R).map(pub); }
      if ((r = match('PUT', '/admin/' + role + 's/:id/status'))) {
        need('ADMIN');
        const u = db.users.find(x => x.id === Number(r.id) && x.role === R);
        if (!u) fail('Record not found');
        u.active = !!body.active; save(db); return pub(u);
      }
      if ((r = match('DELETE', '/admin/' + role + 's/:id'))) {
        need('ADMIN');
        const u = db.users.find(x => x.id === Number(r.id) && x.role === R);
        if (!u) fail('Record not found');
        if (db.appointments.some(a => a.patientId === u.id || a.doctorId === u.id)) fail('Cannot delete: this record has appointments. Deactivate it instead.');
        db.users = db.users.filter(x => x.id !== u.id);
        db.slots = db.slots.filter(s => s.doctorId !== u.id);
        db.subs = db.subs.filter(s => s.patientId !== u.id);
        save(db); return { message: 'Deleted' };
      }
    }
    if (match('POST', '/admin/doctors')) {
      need('ADMIN');
      if (!body.name || !body.email || !body.password || !body.specialization) fail('Name, email, password and specialization are required');
      if (body.password.length < 6) fail('Password must be at least 6 characters');
      if (db.users.some(u => u.email.toLowerCase() === body.email.toLowerCase())) fail('Email is already registered');
      const u = { id: ++db.seq, active: true, role: 'DOCTOR', name: body.name, email: body.email, password: body.password, phone: body.phone || '', specialization: body.specialization, qualification: body.qualification || '', experienceYears: Number(body.experienceYears) || 0, consultationFee: Number(body.consultationFee) || 0, bio: body.bio || '', clinicAddress: body.clinicAddress || '' };
      db.users.push(u); save(db); return pub(u);
    }
    if ((r = match('PUT', '/admin/doctors/:id'))) {
      need('ADMIN');
      const u = db.users.find(x => x.id === Number(r.id) && x.role === 'DOCTOR');
      if (!u) fail('Doctor not found');
      ['name', 'phone', 'specialization', 'qualification', 'experienceYears', 'consultationFee', 'bio', 'clinicAddress'].forEach(k => { if (body[k] !== undefined) u[k] = body[k]; });
      save(db); return pub(u);
    }
    if (match('GET', '/admin/appointments')) {
      need('ADMIN');
      return db.appointments.slice().sort(sortAppts).map(a => apptView(db, a));
    }
    if ((r = match('PUT', '/admin/appointments/:id/status'))) {
      need('ADMIN');
      const a = db.appointments.find(x => x.id === Number(r.id));
      if (!a) fail('Appointment not found');
      changeStatus(db, a, body.status); save(db);
      return apptView(db, a);
    }
    if (match('GET', '/admin/plans')) { need('ADMIN'); return db.plans; }
    if (match('POST', '/admin/plans')) {
      need('ADMIN');
      if (!body.name || !(Number(body.price) >= 0) || !(Number(body.validityDays) > 0) || !(Number(body.consultationLimit) > 0)) fail('Name, price, validity and consultation limit are required');
      const pl = { id: ++db.seq, name: body.name, price: Number(body.price), validityDays: Number(body.validityDays), consultationLimit: Number(body.consultationLimit), description: body.description || '', active: true };
      db.plans.push(pl); save(db); return pl;
    }
    if ((r = match('PUT', '/admin/plans/:id'))) {
      need('ADMIN');
      const pl = db.plans.find(x => x.id === Number(r.id));
      if (!pl) fail('Plan not found');
      if (!body.name || !(Number(body.validityDays) > 0) || !(Number(body.consultationLimit) > 0)) fail('Name, validity and consultation limit are required');
      Object.assign(pl, { name: body.name, price: Number(body.price), validityDays: Number(body.validityDays), consultationLimit: Number(body.consultationLimit), description: body.description || '' });
      save(db); return pl;
    }
    if ((r = match('PUT', '/admin/plans/:id/status'))) {
      need('ADMIN');
      const pl = db.plans.find(x => x.id === Number(r.id));
      if (!pl) fail('Plan not found');
      pl.active = !!body.active; save(db); return pl;
    }

    fail('Mock API: ' + method + ' ' + p + ' is not implemented');
  }

  const strip = v => Array.isArray(v) ? v.map(strip) : (v && typeof v === 'object' ? (({ doctorNotes, ...rest }) => rest)(v) : v);
  async function handle(method, fullPath, body, token) {
    const res = await handleInner(method, fullPath, body, token);
    const m = /^mock\.(\d+)$/.exec(token || '');
    if (m) { const u = load().users.find(x => x.id === Number(m[1])); if (u && u.role === 'PATIENT') return strip(res); }
    return res;
  }

  return { handle, reset() { localStorage.removeItem(KEY); } };
})();
