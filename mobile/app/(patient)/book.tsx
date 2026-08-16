import { useEffect, useState } from "react";
import { Pressable, ScrollView, StyleSheet, Text, View } from "react-native";
import { router } from "expo-router";
import { apiClient, HttpError } from "../../src/api";
import { Button, EmptyState, ErrorBanner, Eyebrow, Field, Screen, Spinner, Title } from "../../src/components/Ui";
import { addDays, formatTime, isoDate } from "../../src/format";
import { colors, radius } from "../../src/theme";
import type { DoctorView, SlotView } from "../../src/types";

export default function BookScreen() {
  const [doctors, setDoctors] = useState<DoctorView[]>([]);
  const [doctorId, setDoctorId] = useState<number | null>(null);
  const [offset, setOffset] = useState(1);
  const [slots, setSlots] = useState<SlotView[] | null>(null);
  const [slot, setSlot] = useState("");
  const [reason, setReason] = useState("Follow-up visit");
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);
  const date = isoDate(addDays(new Date(), offset));

  useEffect(() => {
    apiClient
      .get<DoctorView[]>("/api/doctors")
      .then((list) => {
        setDoctors(list);
        if (list[0]) setDoctorId(list[0].id);
      })
      .catch((err: unknown) => setError(err instanceof HttpError ? err.message : "Could not load doctors."));
  }, []);

  useEffect(() => {
    if (!doctorId) return;
    setSlots(null);
    setSlot("");
    apiClient
      .get<SlotView[]>(`/api/doctors/${doctorId}/slots?date=${date}`)
      .then(setSlots)
      .catch((err: unknown) => setError(err instanceof HttpError ? err.message : "Could not load open times."));
  }, [doctorId, date]);

  async function book() {
    if (!doctorId || !slot) return;
    setBusy(true);
    setError("");
    try {
      await apiClient.post("/api/appointments", { doctorId, startAt: slot, reason });
      router.replace("/(patient)");
    } catch (err) {
      setError(err instanceof HttpError ? err.message : "Booking failed.");
    } finally {
      setBusy(false);
    }
  }

  const selected = doctors.find((d) => d.id === doctorId);

  return (
    <Screen>
      <Eyebrow>Scheduling</Eyebrow>
      <Title>Find an open hour</Title>
      <ScrollView contentContainerStyle={{ gap: 14, paddingBottom: 40 }}>
        {error ? <ErrorBanner message={error} /> : null}
        <Text style={styles.label}>Clinician</Text>
        <ScrollView horizontal showsHorizontalScrollIndicator={false} contentContainerStyle={{ gap: 8 }}>
          {doctors.map((doctor) => (
            <Pressable
              key={doctor.id}
              onPress={() => setDoctorId(doctor.id)}
              style={[styles.chip, doctorId === doctor.id && styles.chipOn]}
            >
              <Text style={[styles.chipText, doctorId === doctor.id && styles.chipTextOn]}>{doctor.name}</Text>
              <Text style={[styles.chipSub, doctorId === doctor.id && { color: "rgba(255,255,255,0.8)" }]}>{doctor.specialty}</Text>
            </Pressable>
          ))}
        </ScrollView>
        {selected?.bio ? <Text style={styles.muted}>{selected.bio}</Text> : null}
        <View style={styles.dateRow}>
          <Button label="Earlier" variant="ghost" onPress={() => setOffset((n) => Math.max(0, n - 1))} />
          <Text style={styles.date}>{date}</Text>
          <Button label="Later" variant="ghost" onPress={() => setOffset((n) => n + 1)} />
        </View>
        <Text style={styles.label}>Open 30-minute slots</Text>
        {slots === null ? <Spinner label="Checking the calendar" /> : null}
        {slots && slots.length === 0 ? <EmptyState title="No times that day" body="Try another date, or a different clinician." /> : null}
        <View style={styles.slotGrid}>
          {slots?.map((item) => (
            <Pressable key={item.startAt} onPress={() => setSlot(item.startAt)} style={[styles.slot, slot === item.startAt && styles.slotOn]}>
              <Text style={[styles.slotText, slot === item.startAt && { color: colors.white }]}>{formatTime(item.startAt)}</Text>
            </Pressable>
          ))}
        </View>
        <Field label="Reason for visit" multiline value={reason} onChangeText={setReason} />
        <Button label={busy ? "Booking…" : "Confirm visit"} onPress={book} disabled={busy || !slot} />
      </ScrollView>
    </Screen>
  );
}

const styles = StyleSheet.create({
  label: { fontWeight: "700", color: colors.ink },
  muted: { color: colors.muted, lineHeight: 20 },
  chip: {
    backgroundColor: colors.white,
    borderWidth: 1,
    borderColor: colors.mist,
    borderRadius: radius.md,
    padding: 12,
    minWidth: 160,
  },
  chipOn: { backgroundColor: colors.teal, borderColor: colors.teal },
  chipText: { fontWeight: "700", color: colors.ink },
  chipTextOn: { color: colors.white },
  chipSub: { color: colors.muted, marginTop: 2, fontSize: 12 },
  dateRow: { flexDirection: "row", alignItems: "center", justifyContent: "space-between" },
  date: { fontWeight: "700", color: colors.ink },
  slotGrid: { flexDirection: "row", flexWrap: "wrap", gap: 8 },
  slot: {
    width: "31%",
    borderRadius: radius.sm,
    borderWidth: 1,
    borderColor: colors.mist,
    backgroundColor: colors.white,
    paddingVertical: 12,
    alignItems: "center",
  },
  slotOn: { backgroundColor: colors.teal, borderColor: colors.teal },
  slotText: { fontWeight: "700", color: colors.ink },
});
