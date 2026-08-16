import { useState } from "react";
import { KeyboardAvoidingView, Platform, ScrollView, StyleSheet, Text, View } from "react-native";
import { Link, router } from "expo-router";
import { HttpError } from "../src/api";
import { dashboardPath, useAuth } from "../src/auth";
import { Button, Eyebrow, Field, Title } from "../src/components/Ui";
import { colors, space } from "../src/theme";

export default function RegisterScreen() {
  const { register } = useAuth();
  const [firstName, setFirstName] = useState("");
  const [lastName, setLastName] = useState("");
  const [email, setEmail] = useState("");
  const [phone, setPhone] = useState("");
  const [dateOfBirth, setDateOfBirth] = useState("1990-01-15");
  const [password, setPassword] = useState("");
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);

  async function submit() {
    setBusy(true);
    setError("");
    try {
      const user = await register({ firstName, lastName, email, phone, dateOfBirth, password });
      router.replace(dashboardPath(user.role) as never);
    } catch (err) {
      setError(err instanceof HttpError ? err.message : "Could not create your account.");
    } finally {
      setBusy(false);
    }
  }

  return (
    <KeyboardAvoidingView style={{ flex: 1, backgroundColor: colors.foam }} behavior={Platform.OS === "ios" ? "padding" : undefined}>
      <ScrollView contentContainerStyle={styles.wrap} keyboardShouldPersistTaps="handled">
        <Eyebrow>Patient intake</Eyebrow>
        <Title>Join Vitaline</Title>
        <Text style={styles.muted}>We’ll only create a patient record. Clinic staff are invited by an admin.</Text>
        <View style={{ gap: 12, marginTop: 18 }}>
          <Field label="First name" value={firstName} onChangeText={setFirstName} />
          <Field label="Last name" value={lastName} onChangeText={setLastName} />
          <Field label="Email" autoCapitalize="none" keyboardType="email-address" value={email} onChangeText={setEmail} />
          <Field label="Phone" keyboardType="phone-pad" value={phone} onChangeText={setPhone} />
          <Field label="Date of birth (YYYY-MM-DD)" value={dateOfBirth} onChangeText={setDateOfBirth} />
          <Field label="Password" secureTextEntry value={password} onChangeText={setPassword} />
          {error ? <Text style={{ color: colors.clay }}>{error}</Text> : null}
          <Button label={busy ? "Creating…" : "Create patient account"} onPress={submit} disabled={busy} />
        </View>
        <Link href="/login" style={styles.link}>
          Already registered? Sign in
        </Link>
      </ScrollView>
    </KeyboardAvoidingView>
  );
}

const styles = StyleSheet.create({
  wrap: { padding: space.lg, paddingTop: 64, paddingBottom: 48 },
  muted: { color: colors.muted, marginTop: 8, lineHeight: 22 },
  link: { marginTop: 18, color: colors.teal, fontWeight: "700" },
});
