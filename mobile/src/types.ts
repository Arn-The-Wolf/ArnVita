export type Role = "ADMIN" | "DOCTOR" | "NURSE" | "PATIENT";
export type AppointmentStatus = "SCHEDULED" | "COMPLETED" | "CANCELLED" | "NO_SHOW";

export type UserSummary = {
  id: number;
  email: string;
  firstName: string;
  lastName: string;
  phone?: string | null;
  role: Role;
  profileId?: number | null;
};

export type AuthResponse = { token: string; user: UserSummary };

export type AppointmentView = {
  id: number;
  patientId: number;
  patientName: string;
  doctorId: number;
  doctorName: string;
  specialty: string;
  startAt: string;
  endAt: string;
  status: AppointmentStatus;
  reason: string;
};

export type DoctorView = {
  id: number;
  userId: number;
  name: string;
  specialty: string;
  bio?: string | null;
  licenseNumber?: string | null;
};

export type SlotView = { startAt: string; endAt: string };
export type AvailabilityWindow = { dayOfWeek: number; startTime: string; endTime: string };
export type TimeOffView = { id: number; startAt: string; endAt: string; reason?: string | null };

export type PatientView = {
  id: number;
  userId: number;
  name: string;
  email: string;
  phone?: string | null;
  dateOfBirth: string;
  bloodType?: string | null;
  emergencyContactName?: string | null;
  emergencyContactPhone?: string | null;
  insuranceNumber?: string | null;
};

export type HistoryView = {
  id: number;
  title: string;
  body: string;
  createdAt: string;
  authorName: string;
  authorRole: Role;
};

export type NoteView = {
  id: number;
  body: string;
  createdAt: string;
  authorName: string;
  authorRole: Role;
};

export type PrescriptionView = {
  id: number;
  medication: string;
  dosage: string;
  instructions: string;
  createdAt: string;
  doctorName: string;
  supersedesId?: number | null;
};

export type UserAdminView = {
  id: number;
  email: string;
  firstName: string;
  lastName: string;
  phone?: string | null;
  role: Role;
  enabled: boolean;
  createdAt: string;
};

export type AnalyticsView = {
  appointmentsThisWeek: number;
  completedThisWeek: number;
  cancelledThisWeek: number;
  noShowsThisWeek: number;
  noShowRate: number;
  scheduledToday: number;
};
