import { useCallback, useState } from "react";
import { Pressable, ScrollView, Text } from "react-native";
import { router, useFocusEffect } from "expo-router";
import { apiClient, HttpError } from "../../src/api";
import { Card, EmptyState, ErrorBanner, Eyebrow, Field, Screen, Spinner, Title } from "../../src/components/Ui";
import { colors } from "../../src/theme";
import type { PatientView } from "../../src/types";

export default function NursePatients() {
  const [items, setItems] = useState<PatientView[] | null>(null);
  const [query, setQuery] = useState("");
  const [error, setError] = useState("");

  useFocusEffect(
    useCallback(() => {
      apiClient
        .get<PatientView[]>("/api/patients")
        .then(setItems)
        .catch((err: unknown) => setError(err instanceof HttpError ? err.message : "Could not load patients."));
    }, []),
  );

  const filtered = (items ?? []).filter((p) => p.name.toLowerCase().includes(query.toLowerCase()) || p.email.toLowerCase().includes(query.toLowerCase()));

  return (
    <Screen>
      <Eyebrow>Floor</Eyebrow>
      <Title>Patients</Title>
      <Field label="Search" value={query} onChangeText={setQuery} placeholder="Name or email" />
      <ScrollView contentContainerStyle={{ gap: 10, paddingBottom: 32 }}>
        {error ? <ErrorBanner message={error} /> : null}
        {!items ? <Spinner label="Loading patients" /> : null}
        {items && filtered.length === 0 ? <EmptyState title="No matches" body="Try a different name." /> : null}
        {filtered.map((patient) => (
          <Pressable key={patient.id} onPress={() => router.push(`/(nurse)/patient/${patient.id}`)}>
            <Card>
              <Text style={{ fontWeight: "700", fontSize: 17, color: colors.ink }}>{patient.name}</Text>
              <Text style={{ color: colors.muted }}>{patient.email}</Text>
            </Card>
          </Pressable>
        ))}
      </ScrollView>
    </Screen>
  );
}
