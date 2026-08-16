import { Redirect, Tabs } from "expo-router";
import { Ionicons } from "@expo/vector-icons";
import { Pressable, Text } from "react-native";
import { useAuth } from "../../src/auth";
import { colors } from "../../src/theme";

export default function PatientLayout() {
  const { user, loading, logout } = useAuth();
  if (loading) return null;
  if (!user) return <Redirect href="/login" />;
  if (user.role !== "PATIENT") return <Redirect href="/" />;

  return (
    <Tabs
      screenOptions={{
        headerTitleStyle: { fontWeight: "700", color: colors.ink },
        headerStyle: { backgroundColor: colors.foam },
        tabBarActiveTintColor: colors.tealDeep,
        tabBarInactiveTintColor: colors.muted,
        tabBarStyle: { backgroundColor: colors.white, borderTopColor: colors.mist },
        headerRight: () => (
          <Pressable onPress={() => logout()} style={{ marginRight: 16 }}>
            <Text style={{ color: colors.muted, fontWeight: "600" }}>Sign out</Text>
          </Pressable>
        ),
      }}
    >
      <Tabs.Screen name="index" options={{ title: "Home", tabBarIcon: ({ color }) => <Ionicons name="home-outline" color={color} size={22} /> }} />
      <Tabs.Screen name="book" options={{ title: "Book", tabBarIcon: ({ color }) => <Ionicons name="calendar-outline" color={color} size={22} /> }} />
      <Tabs.Screen name="history" options={{ title: "Records", tabBarIcon: ({ color }) => <Ionicons name="clipboard-outline" color={color} size={22} /> }} />
    </Tabs>
  );
}
