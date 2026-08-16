import { useCallback, useState } from "react";
import { ScrollView, Text, View } from "react-native";
import { useFocusEffect } from "expo-router";
import { apiClient, HttpError } from "../../src/api";
import { Button, Card, ErrorBanner, Eyebrow, Field, Screen, Spinner, Title } from "../../src/components/Ui";
import { colors } from "../../src/theme";
import type { Role, UserAdminView } from "../../src/types";

const roles: Role[] = ["ADMIN", "DOCTOR", "NURSE", "PATIENT"];

export default function AdminUsers() {
  const [items, setItems] = useState<UserAdminView[] | null>(null);
  const [error, setError] = useState("");
  const [email, setEmail] = useState("");
  const [firstName, setFirstName] = useState("");
  const [lastName, setLastName] = useState("");
  const [password, setPassword] = useState("ClinicDemo!23");
  const [role, setRole] = useState<Role>("NURSE");
  const [specialty, setSpecialty] = useState("Family Medicine");
  const [busy, setBusy] = useState(false);

  const load = useCallback(() => {
    apiClient
      .get<UserAdminView[]>("/api/admin/users")
      .then(setItems)
      .catch((err: unknown) => setError(err instanceof HttpError ? err.message : "Could not load people."));
  }, []);

  useFocusEffect(
    useCallback(() => {
      load();
    }, [load]),
  );

  async function create() {
    setBusy(true);
    setError("");
    try {
      await apiClient.post("/api/admin/users", {
        email,
        password,
        firstName,
        lastName,
        role,
        specialty: role === "DOCTOR" ? specialty : undefined,
        dateOfBirth: role === "PATIENT" ? "1990-01-01" : undefined,
        department: role === "NURSE" ? "Floor" : undefined,
      });
      setEmail("");
      setFirstName("");
      setLastName("");
      load();
    } catch (err) {
      setError(err instanceof HttpError ? err.message : "Could not create user.");
    } finally {
      setBusy(false);
    }
  }

  async function toggle(user: UserAdminView) {
    await apiClient.patch(`/api/admin/users/${user.id}`, { enabled: !user.enabled });
    load();
  }

  return (
    <Screen>
      <Eyebrow>Directory</Eyebrow>
      <Title>People</Title>
      <ScrollView contentContainerStyle={{ gap: 12, paddingBottom: 48 }}>
        {error ? <ErrorBanner message={error} /> : null}
        <Field label="First name" value={firstName} onChangeText={setFirstName} />
        <Field label="Last name" value={lastName} onChangeText={setLastName} />
        <Field label="Email" autoCapitalize="none" value={email} onChangeText={setEmail} />
        <Field label="Temporary password" value={password} onChangeText={setPassword} />
        <View style={{ flexDirection: "row", flexWrap: "wrap", gap: 8 }}>
          {roles.map((item) => (
            <Button key={item} label={item.toLowerCase()} variant={role === item ? "primary" : "ghost"} onPress={() => setRole(item)} />
          ))}
        </View>
        {role === "DOCTOR" ? <Field label="Specialty" value={specialty} onChangeText={setSpecialty} /> : null}
        <Button label={busy ? "Saving…" : "Invite staff or patient"} onPress={() => void create()} disabled={busy} />
        {!items ? <Spinner label="Loading directory" /> : null}
        {items?.map((user) => (
          <Card key={user.id}>
            <Text style={{ fontWeight: "700", color: colors.ink }}>{user.firstName} {user.lastName}</Text>
            <Text style={{ color: colors.muted }}>{user.email} · {user.role.toLowerCase()}</Text>
            <Text style={{ color: user.enabled ? colors.teal : colors.clay }}>{user.enabled ? "Active" : "Disabled"}</Text>
            <Button label={user.enabled ? "Disable" : "Enable"} variant="ghost" onPress={() => void toggle(user)} />
          </Card>
        ))}
      </ScrollView>
    </Screen>
  );
}
