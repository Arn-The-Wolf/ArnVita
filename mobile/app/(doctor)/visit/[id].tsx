import { useCallback, useState } from "react";
import { ScrollView, Text, View } from "react-native";
import { useFocusEffect, useLocalSearchParams } from "expo-router";
import { apiClient, HttpError } from "../../../src/api";
import { Button, Card, ErrorBanner, Field, Screen, Spinner, StatusBadge, Title } from "../../../src/components/Ui";
import { formatDateTime } from "../../../src/format";
import { colors } from "../../../src/theme";
import type { AppointmentView, NoteView, PrescriptionView } from "../../../src/types";

export default function VisitDetail() {
  const { id } = useLocalSearchParams<{ id: string }>();
  const [visit, setVisit] = useState<AppointmentView | null>(null);
  const [notes, setNotes] = useState<NoteView[]>([]);
  const [rx, setRx] = useState<PrescriptionView[]>([]);
  const [note, setNote] = useState("");
  const [med, setMed] = useState("");
  const [dosage, setDosage] = useState("");
  const [instructions, setInstructions] = useState("");
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);

  const load = useCallback(() => {
    if (!id) return;
    Promise.all([
      apiClient.get<AppointmentView>(`/api/appointments/${id}`),
      apiClient.get<NoteView[]>(`/api/appointments/${id}/notes`),
      apiClient.get<PrescriptionView[]>(`/api/appointments/${id}/prescriptions`),
    ])
      .then(([v, n, p]) => {
        setVisit(v);
        setNotes(n);
        setRx(p);
      })
      .catch((err: unknown) => setError(err instanceof HttpError ? err.message : "Could not load this visit."));
  }, [id]);

  useFocusEffect(
    useCallback(() => {
      load();
    }, [load]),
  );

  async function addNote() {
    if (!id || !note.trim()) return;
    setBusy(true);
    try {
      await apiClient.post(`/api/appointments/${id}/notes`, { body: note });
      setNote("");
      load();
    } catch (err) {
      setError(err instanceof HttpError ? err.message : "Could not save note.");
    } finally {
      setBusy(false);
    }
  }

  async function addRx() {
    if (!id || !med.trim()) return;
    setBusy(true);
    try {
      await apiClient.post(`/api/appointments/${id}/prescriptions`, {
        medication: med,
        dosage,
        instructions,
        supersedesId: rx[0]?.id,
      });
      setMed("");
      setDosage("");
      setInstructions("");
      load();
    } catch (err) {
      setError(err instanceof HttpError ? err.message : "Could not save prescription.");
    } finally {
      setBusy(false);
    }
  }

  async function mark(status: string) {
    if (!id) return;
    setBusy(true);
    try {
      await apiClient.patch(`/api/appointments/${id}/status`, { status });
      load();
    } catch (err) {
      setError(err instanceof HttpError ? err.message : "Could not update status.");
    } finally {
      setBusy(false);
    }
  }

  if (!visit && !error) {
    return (
      <Screen>
        <Spinner label="Opening visit" />
      </Screen>
    );
  }

  return (
    <Screen>
      <ScrollView contentContainerStyle={{ gap: 14, paddingBottom: 48 }}>
        {error ? <ErrorBanner message={error} /> : null}
        {visit ? (
          <>
            <Title>{visit.patientName}</Title>
            <Text style={{ color: colors.muted }}>{formatDateTime(visit.startAt)} · {visit.reason}</Text>
            <StatusBadge status={visit.status} />
            <View style={{ flexDirection: "row", gap: 8 }}>
              <View style={{ flex: 1 }}>
                <Button label="Complete" onPress={() => void mark("COMPLETED")} disabled={busy} />
              </View>
              <View style={{ flex: 1 }}>
                <Button label="No-show" variant="ghost" onPress={() => void mark("NO_SHOW")} disabled={busy} />
              </View>
            </View>
          </>
        ) : null}

        <Text style={{ fontWeight: "700" }}>Visit notes</Text>
        {notes.map((item) => (
          <Card key={item.id}>
            <Text style={{ color: colors.muted, fontSize: 12 }}>{formatDateTime(item.createdAt)} · {item.authorName}</Text>
            <Text>{item.body}</Text>
          </Card>
        ))}
        <Field label="Add a timestamped note" multiline value={note} onChangeText={setNote} />
        <Button label="Save note" onPress={() => void addNote()} disabled={busy} />

        <Text style={{ fontWeight: "700", marginTop: 8 }}>Prescriptions</Text>
        {rx.map((item) => (
          <Card key={item.id}>
            <Text style={{ color: colors.muted, fontSize: 12 }}>{formatDateTime(item.createdAt)}</Text>
            <Text style={{ fontWeight: "700" }}>{item.medication}</Text>
            <Text>{item.dosage}</Text>
            <Text style={{ color: colors.muted }}>{item.instructions}</Text>
          </Card>
        ))}
        <Field label="Medication" value={med} onChangeText={setMed} />
        <Field label="Dosage" value={dosage} onChangeText={setDosage} />
        <Field label="Instructions" multiline value={instructions} onChangeText={setInstructions} />
        <Button label="Write prescription version" onPress={() => void addRx()} disabled={busy} />
      </ScrollView>
    </Screen>
  );
}
