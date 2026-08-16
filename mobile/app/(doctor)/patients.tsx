import { useCallback, useState } from "react";
import { Pressable, ScrollView, Text } from "react-native";
import { router, useFocusEffect } from "expo-router";
import { apiClient, HttpError } from "../../src/api";
import { Card, EmptyState, ErrorBanner, Eyebrow, Screen, Spinner, Title } from "../../src/components/Ui";
import { colors } from "../../src/theme";
import type { PatientView } from "../../src/types";

export default function DoctorPatients() {
  const [items, setItems] = useState<PatientView[] | null>(null);
  const [error, setError] = useState("");

  useFocusEffect(
    useCallback(() => {
      apiClient
        .get<PatientView[]>("/api/patients")
        .then(setItems)
        .catch((err: unknown) => setError(err instanceof HttpError ? err.message : "Could not load patients."));
    }, []),
  );

  return (
    <Screen>
      <Eyebrow>Panel</Eyebrow>
      <Title>Patients</Title>
      <ScrollView contentContainerStyle={{ gap: 10, paddingBottom: 32 }}>
        {error ? <ErrorBanner message={error} /> : null}
        {!items ? <Spinner label="Loading the panel" /> : null}
        {items && items.length === 0 ? <EmptyState title="No patients yet" body="Registered patients will appear in this list." /> : null}
        {items?.map((patient) => (
          <Pressable key={patient.id} onPress={() => router.push(`/(doctor)/patient/${patient.id}`)}>
            <Card>
              <Text style={{ fontWeight: "700", fontSize: 17, color: colors.ink }}>{patient.name}</Text>
              <Text style={{ color: colors.muted }}>{patient.email}</Text>
              <Text style={{ color: colors.muted, fontSize: 12 }}>DOB {patient.dateOfBirth} · {patient.bloodType ?? "blood type unknown"}</Text>
            </Card>
          </Pressable>
        ))}
      </ScrollView>
    </Screen>
  );
}
