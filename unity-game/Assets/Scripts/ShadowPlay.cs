using System;
using System.Collections.Generic;
using UnityEngine;

namespace ShadowTheatre
{
    // Same projection and timing as the PICO stage. The desktop adapter supplies input.
    internal sealed class ShadowPlay
    {
        internal enum Phase { Curtain, Entrance, Ready, Recording, Saved, Playing, Missed, Caught }
        internal enum Cue { Borrow, Sneeze, Record, Saved, Replay, Guard, Lock, Drop, Retry, Catch, Bank, Lantern, Harbour }
        internal const float Step = 1f / 60f;
        internal const int TakeTicks = 312;
        internal const int CatchWindow = 120;
        private const int ClaspTicks = 17;
        internal const float CatchDistance = .023f;
        internal const float NearDistance = .085f;

        private static readonly Vector3 BlueStart = new Vector3(.226f, .530f, 1f);
        private static readonly Vector3 RedStart = new Vector3(.770f, .568f, 1.10f);
        private readonly List<Vector3> take = new(TakeTicks + 1);
        private readonly Action<Cue> cue;
        private float entrance, distanceMoved;
        private int quiet, leadingSide = 1, claspTicks;
        private bool guarding;
        private Vector2 transferFrom;

        internal Phase Scene { get; private set; } = Phase.Curtain;
        internal Vector3 Blue { get; private set; } = BlueStart;
        internal Vector3 Red { get; private set; } = RedStart;
        internal int TickIndex { get; private set; }
        internal int Retries { get; private set; }
        internal bool IntroPlayed { get; private set; }
        internal float Guard { get; private set; }
        internal float Sneeze { get; private set; }
        internal float Look { get; private set; }
        internal float Effect { get; private set; }
        internal bool HasTake => take.Count == TakeTicks + 1;
        internal float Opening => Mathf.Clamp01(entrance / 1.40f);
        internal float Remaining => Mathf.Max(0f, (TakeTicks - TickIndex) * Step);
        internal bool Handoff => TickIndex >= TakeTicks - CatchWindow;
        internal float Clasp => claspTicks / (float)ClaspTicks;
        internal Vector2 BlueMark => Project(Blue);
        internal Vector2 RedMark => Project(Red);
        internal float Gap => Vector2.Distance(BlueMark, RedMark);
        internal LanternCourse River { get; }

        internal ShadowPlay(Action<Cue> playCue)
        {
            cue = playCue;
            River = new LanternCourse(playCue);
        }

        internal static Vector2 Project(Vector3 puppet) => new(
            .5f + (puppet.x - .5f) / puppet.z, .5f + (puppet.y - .5f) / puppet.z);

        internal Vector2 Pearl
        {
            get
            {
                Vector2 mark = BlueMark;
                switch (Scene)
                {
                    case Phase.Caught:
                        float t = Mathf.Clamp01(Effect / .28f);
                        return Vector2.Lerp(transferFrom, RedMark + new Vector2(.032f, 0f), t) -
                            new Vector2(0f, .144f * t * (1f - t));
                    case Phase.Missed:
                        return mark + new Vector2(0f, Mathf.Min(.75f, 1.8f * Effect * Effect));
                    default:
                        return mark - new Vector2(.031f, .032f) * Guard;
                }
            }
        }

        internal void Advance()
        {
            switch (Scene)
            {
                case Phase.Curtain:
                    Scene = Phase.Entrance;
                    cue(Cue.Borrow);
                    break;
                case Phase.Ready when IntroPlayed:
                    StartTake();
                    break;
                case Phase.Saved:
                    TickIndex = 0;
                    Blue = take[0];
                    Red = RedStart;
                    Scene = Phase.Playing;
                    cue(Cue.Replay);
                    break;
                case Phase.Missed:
                    TickIndex = TakeTicks - CatchWindow;
                    Blue = take[TickIndex];
                    Effect = 0f;
                    claspTicks = 0;
                    Retries++;
                    Scene = Phase.Playing;
                    cue(Cue.Retry);
                    break;
                case Phase.Caught when River.Complete:
                    StartTake();
                    break;
            }
        }

        internal void Move(Vector3 delta)
        {
            switch (Scene)
            {
                case Phase.Ready:
                    Blue = Bounded(Blue + delta);
                    if (delta.sqrMagnitude <= .000001f) break;
                    distanceMoved += Mathf.Abs(delta.x);
                    quiet = 0;
                    if (!IntroPlayed && Mathf.Abs(delta.x) > .001f)
                        leadingSide = delta.x > 0f ? -1 : 1;
                    Look = Mathf.Clamp(41f * delta.x, -1f, 1f);
                    break;
                case Phase.Recording:
                    Blue = Bounded(Blue + delta);
                    break;
                case Phase.Playing:
                case Phase.Missed:
                    Red = Bounded(Red + delta);
                    break;
                case Phase.Caught when Effect >= .78f:
                    River.Steer(delta);
                    break;
            }
        }

        internal void Tick()
        {
            switch (Scene)
            {
                case Phase.Entrance:
                    entrance += Step;
                    if (Opening >= 1f) Scene = Phase.Ready;
                    break;
                case Phase.Ready:
                    TickIntro();
                    break;
                case Phase.Recording:
                    take.Add(Blue);
                    if (++TickIndex == TakeTicks)
                    {
                        Scene = Phase.Saved;
                        cue(Cue.Saved);
                    }
                    break;
                case Phase.Playing:
                    TickReplay();
                    break;
                case Phase.Missed:
                    Effect = Mathf.Min(2f, Effect + Step);
                    break;
                case Phase.Caught:
                    Effect = Mathf.Min(2f, Effect + Step);
                    if (Effect >= .95f) River.Tick();
                    break;
            }
        }

        private void TickIntro()
        {
            quiet++;
            Look *= .93f;
            Sneeze = Mathf.Max(0f, Sneeze - Step * 1.45f);
            if (IntroPlayed || distanceMoved < .075f || quiet < 26) return;
            IntroPlayed = true;
            Sneeze = 1f;
            cue(Cue.Sneeze);
        }

        private void TickReplay()
        {
            Blue = take[++TickIndex];
            float gap = Gap;
            if (Handoff)
            {
                Guard = 0f;
                guarding = false;
                if (gap <= CatchDistance)
                {
                    if (claspTicks == 0) cue(Cue.Lock);
                    if (++claspTicks == ClaspTicks)
                    {
                        transferFrom = BlueMark;
                        River.Reset(leadingSide);
                        Scene = Phase.Caught;
                        cue(Cue.Catch);
                        return;
                    }
                }
                else claspTicks = 0;
            }
            else
            {
                if (!guarding && gap < .13f)
                {
                    guarding = true;
                    cue(Cue.Guard);
                }
                if (gap > .15f) guarding = false;
                Guard = Mathf.Lerp(Guard, guarding ? 1f : 0f, .24f);
            }
            if (TickIndex == TakeTicks)
            {
                Scene = Phase.Missed;
                cue(Cue.Drop);
            }
        }

        private void StartTake()
        {
            if (Scene == Phase.Caught) Blue = BlueStart;
            take.Clear();
            take.Add(Blue);
            Red = RedStart;
            TickIndex = Retries = claspTicks = 0;
            Effect = Guard = 0f;
            guarding = false;
            River.Reset(leadingSide);
            Scene = Phase.Recording;
            cue(Cue.Record);
        }

        private static Vector3 Bounded(Vector3 position) => new(
            Mathf.Clamp(position.x, .16f, .84f), Mathf.Clamp(position.y, .25f, .78f),
            Mathf.Clamp(position.z, .68f, 1.16f));
    }

    internal sealed class LanternCourse
    {
        internal static readonly float[] Marks = { .28f, .55f, .78f };
        private readonly Action<ShadowPlay.Cue> cue;
        private int leadingSide = 1, settled;
        private bool touchedBank, steering;
        internal int Gate { get; private set; }
        internal int Lights { get; private set; }
        internal float Aim { get; private set; }
        internal float Progress { get; private set; } = .08f;
        internal float Bump { get; private set; }
        internal bool Complete => Gate == Marks.Length;
        internal int Target => Gate == 0 ? leadingSide : Gate == 1 ? -leadingSide : 0;

        internal LanternCourse(Action<ShadowPlay.Cue> playCue) => cue = playCue;

        internal void Reset(int side)
        {
            leadingSide = side;
            Gate = Lights = settled = 0;
            Aim = Bump = 0f;
            Progress = .08f;
            touchedBank = steering = false;
        }

        internal void Steer(Vector3 delta)
        {
            if (Complete || Mathf.Abs(delta.x) < .0001f) return;
            Aim = Mathf.Clamp(Aim + delta.x * .50f, -.18f, .18f);
            steering = true;
        }

        internal void Tick()
        {
            Bump = Mathf.Max(0f, Bump - .075f);
            if (Complete)
            {
                Progress = Mathf.Min(.89f, Progress + .004f);
                return;
            }

            float mark = Marks[Gate];
            if (Progress < mark)
            {
                Progress = Mathf.Min(mark, Progress + .0052f);
                return;
            }

            int target = Target;
            if (target == 0 ? Mathf.Abs(Aim) <= .04f : Aim * target >= .087f)
            {
                if (++settled < 12) return;
                Lights |= 1 << (target + 1);
                ++Gate;
                settled = 0;
                touchedBank = false;
                Bump = 0f;
                cue(Complete ? ShadowPlay.Cue.Harbour : ShadowPlay.Cue.Lantern);
                return;
            }

            settled = 0;
            if (!touchedBank && steering)
            {
                touchedBank = true;
                Bump = 1f;
                cue(ShadowPlay.Cue.Bank);
            }
        }
    }
}
