import { useCallback, useState } from "react";
import { ScrollView, Text } from "react-native";
import { useFocusEffect } from "expo-router";
import { apiClient, HttpError } from "../../src/api";
import { useAuth } from "../../src/auth";
import { Card, EmptyState, ErrorBanner, Eyebrow, Screen, Spinner, Title } from "../../src/components/Ui";
import { formatDateTime } from "../../src/format";
import { colors } from "../../src/theme";
import type { HistoryView, PrescriptionView } from "../../src/types";

export default function PatientHistory() {
  const { user } = useAuth();
  const [history, setHistory] = useState<HistoryView[] | null>(null);
  const [rx, setRx] = useState<PrescriptionView[] | null>(null);
  const [error, setError] = useState("");

  useFocusEffect(
    useCallback(() => {
      if (!user?.profileId) return;
      setError("");
      Promise.all([
        apiClient.get<HistoryView[]>(`/api/patients/${user.profileId}/history`),
        apiClient.get<PrescriptionView[]>(`/api/patients/${user.profileId}/prescriptions`),
      ])
        .then(([h, p]) => {
          setHistory(h);
          setRx(p);
        })
        .catch((err: unknown) => setError(err instanceof HttpError ? err.message : "Could not load your chart."));
    }, [user?.profileId]),
  );

  return (
    <Screen>
      <Eyebrow>Chart</Eyebrow>
      <Title>Your medical history</Title>
      <ScrollView contentContainerStyle={{ gap: 14, paddingBottom: 40 }}>
        {error ? <ErrorBanner message={error} /> : null}
        {!history ? <Spinner label="Opening your chart" /> : null}
        <Text style={{ fontWeight: "700", color: colors.ink }}>History</Text>
        {history && history.length === 0 ? <EmptyState title="No history yet" body="Your clinicians will add timestamped entries after visits." /> : null}
        {history?.map((entry) => (
          <Card key={entry.id}>
            <Text style={{ color: colors.muted, fontSize: 12 }}>{formatDateTime(entry.createdAt)} · {entry.authorName}</Text>
            <Text style={{ fontWeight: "700", fontSize: 16 }}>{entry.title}</Text>
            <Text style={{ color: colors.muted }}>{entry.body}</Text>
          </Card>
        ))}
        <Text style={{ fontWeight: "700", color: colors.ink, marginTop: 8 }}>Prescriptions</Text>
        {rx && rx.length === 0 ? <EmptyState title="No prescriptions" body="When a doctor writes one, a new version is appended — never overwritten." /> : null}
        {rx?.map((item) => (
          <Card key={item.id}>
            <Text style={{ color: colors.muted, fontSize: 12 }}>{formatDateTime(item.createdAt)} · {item.doctorName}</Text>
            <Text style={{ fontWeight: "700", fontSize: 16 }}>{item.medication}</Text>
            <Text>{item.dosage}</Text>
            <Text style={{ color: colors.muted }}>{item.instructions}</Text>
          </Card>
        ))}
      </ScrollView>
    </Screen>
  );
}
