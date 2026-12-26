from schemas.compare import CompareRequest, CompareResponse, ComparableProfile, RadarDimension


def _lang_score(p: ComparableProfile) -> float:
    return round(min(100.0, len(set(p.languages)) * 18.0), 1)


def _diversity_score(p: ComparableProfile) -> float:
    base = min(75.0, p.non_fork_repos * 8.5)
    star_bonus = min(25.0, (p.stars_total ** 0.5) * 2.0) if p.stars_total > 0 else 0.0
    return round(min(100.0, base + star_bonus), 1)


def _docs_score(p: ComparableProfile) -> float:
    if p.non_fork_repos == 0:
        return 0.0
    ratio = p.strong_docs_count / p.non_fork_repos
    return round(min(100.0, 25.0 + ratio * 75.0), 1) if p.strong_docs_count > 0 else 20.0


def _tech_score(p: ComparableProfile) -> float:
    return round(min(100.0, len(set(p.technologies)) * 14.0), 1)


def _coding_score(p: ComparableProfile) -> float:
    if not p.coding_available:
        return 0.0
    solved_part = min(65.0, p.problems_solved * 0.2)
    rating_part = min(35.0, max(0.0, ((p.highest_rating or 0) - 1000) / 60.0)) if p.highest_rating else 0.0
    return round(min(100.0, solved_part + rating_part), 1)


def _readiness_score(p: ComparableProfile) -> float:
    if p.role_readiness_score is not None:
        return round(min(100.0, p.role_readiness_score), 1)
    # Conservative fallback for GitHub-only profiles based on breadth & polish
    return round(min(100.0, (_lang_score(p) + _tech_score(p) + _diversity_score(p)) / 3.0), 1)


def compare_profiles(req: CompareRequest) -> CompareResponse:
    me = req.current_user
    peer = req.peer

    my_langs = {x.lower(): x for x in me.languages}
    peer_langs = {x.lower(): x for x in peer.languages}
    shared_langs = sorted(my_langs[k] for k in my_langs.keys() & peer_langs.keys())
    peer_only_langs = sorted(peer_langs[k] for k in peer_langs.keys() - my_langs.keys())
    my_only_langs = sorted(my_langs[k] for k in my_langs.keys() - peer_langs.keys())

    my_tech = {x.lower(): x for x in me.technologies}
    peer_tech = {x.lower(): x for x in peer.technologies}
    shared_tech = sorted(my_tech[k] for k in my_tech.keys() & peer_tech.keys())
    peer_only_tech = sorted(peer_tech[k] for k in peer_tech.keys() - my_tech.keys())

    radar = [
        RadarDimension(dimension="Language Breadth", you=_lang_score(me), peer=_lang_score(peer)),
        RadarDimension(dimension="Project Diversity", you=_diversity_score(me), peer=_diversity_score(peer)),
        RadarDimension(dimension="Tech Stack", you=_tech_score(me), peer=_tech_score(peer)),
        RadarDimension(dimension="Docs & Polish", you=_docs_score(me), peer=_docs_score(peer)),
        RadarDimension(dimension="DSA & Coding", you=_coding_score(me), peer=_coding_score(peer)),
        RadarDimension(dimension="Role Readiness", you=_readiness_score(me), peer=_readiness_score(peer)),
    ]

    your_strengths: list[str] = []
    peer_strengths: list[str] = []
    recs: list[str] = []

    if len(my_langs) > len(peer_langs):
        your_strengths.append(f"Broader programming language evidence ({len(my_langs)} vs {len(peer_langs)} languages).")
    elif len(peer_langs) > len(my_langs):
        peer_strengths.append(f"Demonstrates more programming languages ({len(peer_langs)} vs {len(my_langs)}).")

    if me.non_fork_repos > peer.non_fork_repos:
        your_strengths.append(f"More original non-fork projects synced ({me.non_fork_repos} vs {peer.non_fork_repos}).")
    elif peer.non_fork_repos > me.non_fork_repos:
        peer_strengths.append(f"More original public repositories ({peer.non_fork_repos} vs {me.non_fork_repos}).")

    if len(my_tech) > len(peer_tech):
        your_strengths.append(f"Wider detected technology & framework footprint ({len(my_tech)} vs {len(peer_tech)}).")
    elif len(peer_tech) > len(my_tech):
        peer_strengths.append(f"More detected frameworks/tools across repositories ({len(peer_tech)} vs {len(my_tech)}).")

    if me.coding_available and not peer.coding_available:
        your_strengths.append(f"Verified competitive programming activity tracked ({me.problems_solved} problems solved); peer's coding platform data is unavailable.")
    elif peer.coding_available and not me.coding_available:
        peer_strengths.append(f"Shows verified coding platform data ({peer.problems_solved} problems solved). Connect your coding accounts for an apples-to-apples comparison.")
        recs.append("Connect Codeforces or LeetCode in Coding Platforms to benchmark your DSA profile fairly.")
    elif me.coding_available and peer.coding_available:
        if me.problems_solved > peer.problems_solved:
            your_strengths.append(f"Higher tracked coding problem count ({me.problems_solved} vs {peer.problems_solved}).")
        elif peer.problems_solved > me.problems_solved:
            peer_strengths.append(f"Higher tracked coding problem count ({peer.problems_solved} vs {me.problems_solved}).")
        if (me.highest_rating or 0) > (peer.highest_rating or 0):
            your_strengths.append(f"Higher peak coding rating ({me.highest_rating} vs {peer.highest_rating or 'unrated'}).")
        elif (peer.highest_rating or 0) > (me.highest_rating or 0):
            peer_strengths.append(f"Higher peak coding rating ({peer.highest_rating} vs {me.highest_rating or 'unrated'}).")

    if peer_only_langs:
        recs.append(f"Consider exploring {', '.join(peer_only_langs[:3])} if relevant to your target role.")
    if peer_only_tech:
        recs.append(f"Technologies visible in {peer.label}'s work but not yours: {', '.join(peer_only_tech[:4])}.")
    if me.strong_docs_count < peer.strong_docs_count:
        recs.append("Strengthen repository READMEs with architecture notes, setup instructions, and screenshots.")
    if not recs:
        recs.append("Focus on deepening architecture quality, automated testing, and system design depth in your flagship projects.")

    if not your_strengths:
        your_strengths.append("Sync additional GitHub repositories or coding platforms to surface more comparative evidence.")
    if not peer_strengths:
        peer_strengths.append(f"Limited public evidence available for {peer.label} across the compared dimensions.")

    summary = (
        f"Compared {me.label} against {peer.label} ({peer.source.replace('_', ' ').title()}). "
        f"Shared {len(shared_langs)} language(s) and {len(shared_tech)} detected technology/technologies. "
        f"Comparison evaluates breadth, project originality, documentation, and available DSA evidence rather than raw commit counts."
    )

    fairness = [
        "Developer quality is never reduced to raw commit counts or problem counts alone.",
        "GitHub-only public lookups cannot view private repositories or coding platform profiles — DSA axis reads 0 when unavailable, not as low skill.",
        "Private DevScope accounts are strictly excluded from peer comparison.",
    ]

    return CompareResponse(
        summary=summary,
        radar_dimensions=radar,
        your_strengths=your_strengths,
        peer_strengths=peer_strengths,
        shared_languages=shared_langs,
        peer_unique_languages=peer_only_langs,
        your_unique_languages=my_only_langs,
        shared_technologies=shared_tech,
        peer_unique_technologies=peer_only_tech,
        recommended_learning_areas=recs,
        fairness_notes=fairness,
    )
