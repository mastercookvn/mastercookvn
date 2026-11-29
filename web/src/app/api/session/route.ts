import { getSession } from "@/lib/auth";

/** Who is signed in, for client screens that record the actor of an action. */
export async function GET() {
  const session = await getSession();
  return Response.json(session, { headers: { "Cache-Control": "no-store" } });
}
