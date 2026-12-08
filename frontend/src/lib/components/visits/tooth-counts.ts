/** How many acts touched each tooth, over all [visits] ('36' -> 3). */
export function toothCounts(visits: { acts: { teeth: string }[] }[]): Map<string, number> {
	const counts = new Map<string, number>();
	for (const visit of visits)
		for (const act of visit.acts)
			for (const tooth of act.teeth.split(',').filter(Boolean)) counts.set(tooth, (counts.get(tooth) ?? 0) + 1);
	return counts;
}
