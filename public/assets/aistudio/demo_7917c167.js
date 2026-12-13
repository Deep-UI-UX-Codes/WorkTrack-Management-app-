
/* =====================================
   WORKTRACK PRO - DEMO VERSION
   HR | MANAGEMENT | EMPLOYEE
===================================== */

const $ = id => document.getElementById(id);

const STORAGE = "worktrack_demo_data";

let demoRole = "";
let demoUser = "";
let demoActive = false;

function getInitialData() {
  return {
    employees: [
      {id:1,name:"Rahul Sharma",department:"IT",salary:30000},
      {id:2,name:"Priya Verma",department:"HR",salary:28000},
      {id:3,name:"Amit Kumar",department:"Sales",salary:35000},
      {id:4,name:"Neha Singh",department:"Finance",salary:32000},
      {id:5,name:"Rohit Patel",department:"IT",salary:27000}
    ],
    attendance: [],
    leaves: [],
    tasks: []
  };
}

function loadData() {
  try {
    return JSON.parse(localStorage.getItem(STORAGE)) || getInitialData();
  } catch {
    return getInitialData();
  }
}

let db = loadData();

function saveData() {
  localStorage.setItem(STORAGE,JSON.stringify(db));
}

function dateToday() {
  const d = new Date();
  return d.getFullYear()+"-"+String(d.getMonth()+1).padStart(2,"0")+"-"+String(d.getDate()).padStart(2,"0");
}

function currentTime() {
  return new Date().toLocaleTimeString("en-IN",{
    hour:"2-digit",
    minute:"2-digit"
  });
}

function escapeHTML(value) {
  return String(value ?? "").replace(/[&<>"']/g,c=>({
    "&":"&amp;",
    "<":"&lt;",
    ">":"&gt;",
    '"':"&quot;",
    "'":"&#39;"
  }[c]));
}

// DEMO LOGIN
function startDemo(role,userId) {
  demoRole = role;
  demoUser = userId;
  demoActive = true;

  window.WORKTRACK_DEMO = true;

  if ($("loginScreen")) $("loginScreen").hidden = true;
  if ($("app")) $("app").hidden = false;

  const name = role === "Employee"
    ? db.employees.find(e=>e.id==userId)?.name
    : role === "HR" ? "Demo HR Admin" : "Demo Manager";

  if ($("userName")) $("userName").textContent = name || "Demo User";
  if ($("userRole")) $("userRole").textContent = role;

  showDemoPage("dashboard");
  renderDemo();
}

// ROLE BUTTONS
$("startDemoBtn")?.addEventListener("click",()=>{
  const role = $("demoRole")?.value;

  if(role === "Employee") {
    const id = $("demoEmployee")?.value;
    if(!id) return alert("Employee select karein.");
    startDemo("Employee",id);
  } else if(role === "HR" || role === "Management") {
    startDemo(role,"admin");
  } else {
    alert("Role select karein.");
  }
});

// NAVIGATION
function showDemoPage(page) {
  document.querySelectorAll(".page").forEach(p=>p.hidden=true);

  if($(page)) $(page).hidden=false;

  document.querySelectorAll(".nav").forEach(n=>{
    n.classList.toggle("active",n.dataset.page===page);
  });

  if($("pageTitle")) $("pageTitle").textContent=page;
}

document.querySelectorAll(".nav").forEach(nav=>{
  nav.addEventListener("click",()=>{
    if(!demoActive)return;
    showDemoPage(nav.dataset.page);
    renderDemo();
  });
});

// LOGOUT
$("logoutBtn")?.addEventListener("click",()=>{
  demoActive=false;
  demoRole="";
  demoUser="";
  window.WORKTRACK_DEMO=false;

  if($("app")) $("app").hidden=true;
  if($("loginScreen")) $("loginScreen").hidden=false;
});

// ADD EMPLOYEE
$("employeeForm")?.addEventListener("submit",e=>{
  if(!demoActive)return;
  e.preventDefault();

  if(demoRole!=="HR")return alert("Only HR can add employees.");

  const name=$("empName").value.trim();
  const department=$("empDepartment").value;
  const salary=Number($("empSalary").value)||0;

  if(!name)return alert("Employee name required.");

  db.employees.push({
    id:Date.now(),
    name,
    department,
    salary
  });

  saveData();
  $("employeeForm").reset();
  renderDemo();

  alert("New employee added!");
});

// ATTENDANCE
function markAttendance(id,status) {
  const existing=db.attendance.find(a=>
    a.id==id && a.date===dateToday()
  );

  if(existing) {
    existing.status=status;
  } else {
    db.attendance.push({
      id,
      date:dateToday(),
      status,
      checkIn:status==="Present"?currentTime():"",
      checkOut:""
    });
  }

  saveData();
  renderDemo();
}

function employeeCheckIn() {
  if(!demoActive || demoRole!=="Employee")return;

  const existing=db.attendance.find(a=>
    a.id==demoUser && a.date===dateToday()
  );

  if(existing)return alert("Attendance already marked.");

  db.attendance.push({
    id:demoUser,
    date:dateToday(),
    status:"Present",
    checkIn:currentTime(),
    checkOut:""
  });

  saveData();
  renderDemo();
  alert("Attendance marked successfully!");
}

function employeeCheckOut() {
  if(!demoActive || demoRole!=="Employee")return;

  const record=db.attendance.find(a=>
    a.id==demoUser && a.date===dateToday()
  );

  if(!record || record.checkOut)return alert("Check-in required first.");

  record.checkOut=currentTime();
  saveData();
  renderDemo();
  alert("Check-out successful!");
}

$("checkInBtn")?.addEventListener("click",employeeCheckIn);
$("checkOutBtn")?.addEventListener("click",employeeCheckOut);

// LEAVE APPLICATION
$("leaveForm")?.addEventListener("submit",e=>{
  if(!demoActive)return;
  e.preventDefault();

  if(demoRole!=="Employee")return alert("Employee login required.");

  db.leaves.push({
    id:Date.now(),
    employee:db.employees.find(x=>x.id==demoUser)?.name,
    type:$("leaveType").value,
    reason:$("leaveReason").value,
    status:"Pending"
  });

  saveData();
  $("leaveForm").reset();
  renderDemo();

  alert("Leave application submitted!");
});

// TASK ASSIGNMENT
$("taskForm")?.addEventListener("submit",e=>{
  if(!demoActive)return;
  e.preventDefault();

  if(demoRole==="Employee")return alert("Only HR or Management can assign tasks.");

  db.tasks.push({
    id:Date.now(),
    employeeId:$("taskEmployee").value,
    title:$("taskTitle").value,
    status:"Pending"
  });

  saveData();
  $("taskForm").reset();
  renderDemo();

  alert("Task assigned successfully!");
});

// RENDER EMPLOYEES
function renderEmployees() {
  if(!$("employeeTable"))return;

  $("employeeTable").innerHTML=db.employees.map(e=>`
    <tr>
      <td>${escapeHTML(e.name)}</td>
      <td>${escapeHTML(e.department)}</td>
      <td>₹${e.salary}</td>
      <td>${demoRole==="HR"?
        `<button data-delete="${e.id}">Delete</button>`:"View"}</td>
    </tr>
  `).join("");
}

// RENDER ATTENDANCE
function renderAttendance() {
  if(!$("attendanceTable"))return;

  const list=demoRole==="Employee"
    ? db.employees.filter(e=>e.id==demoUser)
    : db.employees;

  $("attendanceTable").innerHTML=list.map(e=>{
    const r=db.attendance.find(a=>a.id==e.id&&a.date===dateToday());

    return `
      <tr>
        <td>${escapeHTML(e.name)}</td>
        <td>${escapeHTML(r?.status||"Pending")}</td>
        <td>${escapeHTML(r?.checkIn||"-")}</td>
        <td>${escapeHTML(r?.checkOut||"-")}</td>
        <td>${demoRole!=="Employee"?`
          <button data-mark="${e.id}" data-status="Present">Present</button>
          <button data-mark="${e.id}" data-status="Absent">Absent</button>
          <button data-mark="${e.id}" data-status="Leave">Leave</button>
        `:"Self Attendance"}</td>
      </tr>
    `;
  }).join("");
}

// RENDER LEAVES
function renderLeaves() {
  if(!$("leaveTable"))return;

  $("leaveTable").innerHTML=db.leaves.filter(l=>
    demoRole!=="Employee" || l.employee===db.employees.find(e=>e.id==demoUser)?.name
  ).map(l=>`
    <tr>
      <td>${escapeHTML(l.employee)}</td>
      <td>${escapeHTML(l.type)}</td>
      <td>${escapeHTML(l.reason)}</td>
      <td>${escapeHTML(l.status)}</td>
      <td>${demoRole!=="Employee"&&l.status==="Pending"?`
        <button data-leave="${l.id}" data-status="Approved">Approve</button>
        <button data-leave="${l.id}" data-status="Rejected">Reject</button>
      `:"-"}</td>
    </tr>
  `).join("");
}

// RENDER TASKS
function renderTasks() {
  if(!$("taskTable"))return;

  $("taskTable").innerHTML=db.tasks.filter(t=>
    demoRole!=="Employee" || t.employeeId==demoUser
  ).map(t=>`
    <tr>
      <td>${escapeHTML(t.title)}</td>
      <td>${escapeHTML(db.employees.find(e=>e.id==t.employeeId)?.name||"")}</td>
      <td>${escapeHTML(t.status)}</td>
      <td>${demoRole==="Employee"?`
        <button data-task="${t.id}" data-status="Completed">Complete</button>
      `:"-"}</td>
    </tr>
  `).join("");
}

// BUTTON ACTIONS
document.addEventListener("click",e=>{
  if(!demoActive)return;

  const mark=e.target.closest("[data-mark]");
  if(mark && (demoRole==="HR"||demoRole==="Management")) {
    markAttendance(mark.dataset.mark,mark.dataset.status);
  }

  const del=e.target.closest("[data-delete]");
  if(del && demoRole==="HR") {
    if(confirm("Delete employee?")) {
      db.employees=db.employees.filter(x=>x.id!=del.dataset.delete);
      saveData();
      renderDemo();
    }
  }

  const leave=e.target.closest("[data-leave]");
  if(leave && (demoRole==="HR"||demoRole==="Management")) {
    const l=db.leaves.find(x=>x.id==leave.dataset.leave);
    if(l)l.status=leave.dataset.status;
    saveData();
    renderDemo();
  }

  const task=e.target.closest("[data-task]");
  if(task && demoRole==="Employee") {
    const t=db.tasks.find(x=>x.id==task.dataset.task);
    if(t && t.employeeId==demoUser)t.status="Completed";
    saveData();
    renderDemo();
  }
});

// DASHBOARD
function renderDashboard() {
  const total=db.employees.length;
  const present=db.attendance.filter(a=>
    a.date===dateToday()&&a.status==="Present"
  ).length;
  const absent=db.attendance.filter(a=>
    a.date===dateToday()&&a.status==="Absent"
  ).length;
  const pending=db.leaves.filter(l=>l.status==="Pending").length;

  if($("totalEmployees"))$("totalEmployees").textContent=total;
  if($("presentCount"))$("presentCount").textContent=present;
  if($("absentCount"))$("absentCount").textContent=absent;
  if($("pendingCount"))$("pendingCount").textContent=pending;
}

// DEMO RESET
$("resetDemoBtn")?.addEventListener("click",()=>{
  if(!demoActive)return;
  if(!confirm("Reset demo data?"))return;

  db=getInitialData();
  saveData();
  renderDemo();
  alert("Demo reset successfully!");
});

// PREMIUM
$("premiumBtn")?.addEventListener("click",()=>{
  alert("WorkTrack Pro Premium plans coming soon. Demo mein payment active nahi hai.");
});

// RENDER EVERYTHING
function renderDemo() {
  if(!demoActive)return;

  renderDashboard();
  renderEmployees();
  renderAttendance();
  renderLeaves();
  renderTasks();
}

console.log("WorkTrack Pro Demo Ready!");

function downloadAttendanceCSV() {
  if (!demoActive) {
    alert("Please start demo first.");
    return;
  }

  const rows = [
    ["Employee Name","Date","Status","Check In","Check Out"]
  ];

  db.attendance.forEach(a => {
    const emp = db.employees.find(e => e.id == a.id);

    rows.push([
      emp?.name || "Unknown",
      a.date,
      a.status,
      a.checkIn || "",
      a.checkOut || ""
    ]);
  });

  const csv = rows.map(row =>
    row.map(value =>
      '"' + String(value).replace(/"/g,'""') + '"'
    ).join(",")
  ).join("\r\n");

  const blob = new Blob(
    ["\uFEFF" + csv],
    {type:"text/csv;charset=utf-8;"}
  );

  const url = URL.createObjectURL(blob);
  const link = document.createElement("a");

  link.href = url;
  link.download = "WorkTrack-Pro-Attendance.csv";

  document.body.appendChild(link);
  link.click();
  link.remove();

  setTimeout(() => URL.revokeObjectURL(url),1000);
}

document.getElementById("exportBtn")
  ?.addEventListener("click",downloadAttendanceCSV);
