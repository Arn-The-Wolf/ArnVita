import { useCallback, useState } from "react";
import { ScrollView, Text } from "react-native";
import { useFocusEffect, useLocalSearchParams } from "expo-router";
import { apiClient, HttpError } from "../../../src/api";
import { Button, Card, ErrorBanner, Field, Screen, Spinner, Title } from "../../../src/components/Ui";
import { formatDateTime } from "../../../src/format";
import { colors } from "../../../src/theme";
import type { HistoryView, PatientView, PrescriptionView } from "../../../src/types";

export default function PatientChart() {
  const { id } = useLocalSearchParams<{ id: string }>();
  const [patient, setPatient] = useState<PatientView | null>(null);
  const [history, setHistory] = useState<HistoryView[]>([]);
  const [rx, setRx] = useState<PrescriptionView[]>([]);
  const [title, setTitle] = useState("");
  const [body, setBody] = useState("");
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);

  const load = useCallback(() => {
    if (!id) return;
    Promise.all([
      apiClient.get<PatientView>(`/api/patients/${id}`),
      apiClient.get<HistoryView[]>(`/api/patients/${id}/history`),
      apiClient.get<PrescriptionView[]>(`/api/patients/${id}/prescriptions`),
    ])
      .then(([p, h, prescriptions]) => {
        setPatient(p);
        setHistory(h);
        setRx(prescriptions);
      })
      .catch((err: unknown) => setError(err instanceof HttpError ? err.message : "Could not open this chart."));
  }, [id]);

  useFocusEffect(
    useCallback(() => {
      load();
    }, [load]),
  );

  async function addHistory() {
    if (!id || !title.trim()) return;
    setBusy(true);
    try {
      await apiClient.post(`/api/patients/${id}/history`, { title, body });
      setTitle("");
      setBody("");
      load();
    } catch (err) {
      setError(err instanceof HttpError ? err.message : "Could not append history.");
    } finally {
      setBusy(false);
    }
  }

  if (!patient && !error) {
    return (
      <Screen>
        <Spinner label="Opening chart" />
      </Screen>
    );
  }

  return (
    <Screen>
      <ScrollView contentContainerStyle={{ gap: 12, paddingBottom: 40 }}>
        {error ? <ErrorBanner message={error} /> : null}
        {patient ? (
          <>
            <Title>{patient.name}</Title>
            <Text style={{ color: colors.muted }}>
              {patient.email} · DOB {patient.dateOfBirth} · {patient.bloodType ?? "—"}
            </Text>
            <Text style={{ color: colors.muted }}>
              Emergency {patient.emergencyContactName ?? "—"} {patient.emergencyContactPhone ?? ""}
            </Text>
          </>
        ) : null}
        <Field label="History title" value={title} onChangeText={setTitle} />
        <Field label="Entry" multiline value={body} onChangeText={setBody} />
        <Button label="Append history entry" onPress={() => void addHistory()} disabled={busy} />
        {history.map((entry) => (
          <Card key={entry.id}>
            <Text style={{ color: colors.muted, fontSize: 12 }}>{formatDateTime(entry.createdAt)} · {entry.authorName}</Text>
            <Text style={{ fontWeight: "700" }}>{entry.title}</Text>
            <Text style={{ color: colors.muted }}>{entry.body}</Text>
          </Card>
        ))}
        <Text style={{ fontWeight: "700", marginTop: 8 }}>Prescriptions</Text>
        {rx.map((item) => (
          <Card key={item.id}>
            <Text style={{ color: colors.muted, fontSize: 12 }}>{formatDateTime(item.createdAt)}</Text>
            <Text style={{ fontWeight: "700" }}>{item.medication}</Text>
            <Text>{item.dosage}</Text>
            <Text style={{ color: colors.muted }}>{item.instructions}</Text>
          </Card>
        ))}
      </ScrollView>
    </Screen>
  );
}
