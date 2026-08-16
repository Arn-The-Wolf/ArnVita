import { useCallback, useState } from "react";
import { ScrollView, Text, View } from "react-native";
import { useFocusEffect, useLocalSearchParams } from "expo-router";
import { apiClient, HttpError } from "../../../src/api";
import { Button, Card, ErrorBanner, Field, Screen, Spinner, StatusBadge, Title } from "../../../src/components/Ui";
import { formatDateTime } from "../../../src/format";
import { colors } from "../../../src/theme";
import type { AppointmentView, NoteView } from "../../../src/types";

export default function NurseVisit() {
  const { id } = useLocalSearchParams<{ id: string }>();
  const [visit, setVisit] = useState<AppointmentView | null>(null);
  const [notes, setNotes] = useState<NoteView[]>([]);
  const [note, setNote] = useState("");
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);

  const load = useCallback(() => {
    if (!id) return;
    Promise.all([
      apiClient.get<AppointmentView>(`/api/appointments/${id}`),
      apiClient.get<NoteView[]>(`/api/appointments/${id}/notes`),
    ])
      .then(([v, n]) => {
        setVisit(v);
        setNotes(n);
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
          <View>
            <Title>{visit.patientName}</Title>
            <Text style={{ color: colors.muted }}>{visit.doctorName} · {formatDateTime(visit.startAt)}</Text>
            <StatusBadge status={visit.status} />
          </View>
        ) : null}
        {notes.map((item) => (
          <Card key={item.id}>
            <Text style={{ color: colors.muted, fontSize: 12 }}>{formatDateTime(item.createdAt)} · {item.authorName}</Text>
            <Text>{item.body}</Text>
          </Card>
        ))}
        <Field label="Rooming / visit note" multiline value={note} onChangeText={setNote} />
        <Button label="Save note" onPress={() => void addNote()} disabled={busy} />
      </ScrollView>
    </Screen>
  );
}
