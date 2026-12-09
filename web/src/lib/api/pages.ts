type Page<Item> = { items?: Item[]; hasNext?: boolean };

/** Largest page Spring serves (PageQuery size ≤ 100). */
export const MAX_PAGE_SIZE = 100;

/** Follows `hasNext` until every record of a list endpoint is loaded. */
export async function fetchAllPages<Item>(
  fetchPage: (page: number) => Promise<Page<Item>>
): Promise<Item[]> {
  const items: Item[] = [];
  for (let page = 0; ; page++) {
    const result = await fetchPage(page);
    items.push(...(result.items ?? []));
    if (!result.hasNext) return items;
  }
}
