
rules_version = '2';

service cloud.firestore {
  match /databases/{database}/documents {

    function signedIn() {
      return request.auth != null;
    }

    function myProfile() {
      return get(/databases/$(database)/documents/users/$(request.auth.uid)).data;
    }

    function sameCompany(companyId) {
      return signedIn()
        && myProfile().companyId == companyId;
    }

    function isHR() {
      return signedIn() && myProfile().role == 'HR';
    }

    function isManager() {
      return signedIn()
        && myProfile().role in ['HR','Management'];
    }

    function own(uid) {
      return signedIn() && request.auth.uid == uid;
    }

    match /users/{userId} {
      allow read: if own(userId);
      allow create, update, delete: if false;
    }

    match /employees/{employeeId} {
      allow read: if sameCompany(resource.data.companyId)
        && (isManager() || own(resource.data.uid));

      allow create: if isHR()
        && sameCompany(request.resource.data.companyId);

      allow update: if isHR()
        && sameCompany(resource.data.companyId)
        && request.resource.data.companyId == resource.data.companyId;

      allow delete: if isHR()
        && sameCompany(resource.data.companyId);
    }

    match /attendance/{attendanceId} {
      allow read: if sameCompany(resource.data.companyId)
        && (isManager() || own(resource.data.uid));

      allow create: if sameCompany(request.resource.data.companyId)
        && (isManager() || own(request.resource.data.uid));

      allow update: if sameCompany(resource.data.companyId)
        && (isManager() || (
          own(resource.data.uid)
          && request.resource.data.diff(resource.data).affectedKeys()
             .hasOnly(['checkOut'])
          && request.resource.data.checkOut is string
        ));

      allow delete: if isHR()
        && sameCompany(resource.data.companyId);
    }

    match /leaves/{leaveId} {
      allow read: if sameCompany(resource.data.companyId)
        && (isManager() || own(resource.data.uid));

      allow create: if sameCompany(request.resource.data.companyId)
        && own(request.resource.data.uid)
        && request.resource.data.status == 'Pending';

      allow update: if isManager()
        && sameCompany(resource.data.companyId)
        && request.resource.data.diff(resource.data).affectedKeys()
          .hasOnly(['status'])
        && request.resource.data.status in ['Approved','Rejected'];

      allow delete: if isHR()
        && sameCompany(resource.data.companyId);
    }

    match /tasks/{taskId} {
      allow read: if sameCompany(resource.data.companyId)
        && (isManager() || own(resource.data.uid));

      allow create: if isManager()
        && sameCompany(request.resource.data.companyId);

      allow update: if sameCompany(resource.data.companyId)
        && (isManager() || (
          own(resource.data.uid)
          && request.resource.data.diff(resource.data).affectedKeys()
            .hasOnly(['status'])
          && request.resource.data.status in ['Pending','In Progress','Completed']
        ));

      allow delete: if isManager()
        && sameCompany(resource.data.companyId);
    }

    match /announcements/{announcementId} {
      allow read: if sameCompany(resource.data.companyId);

      allow create: if isManager()
        && sameCompany(request.resource.data.companyId);

      allow update, delete: if isHR()
        && sameCompany(resource.data.companyId);
    }
  }
}
