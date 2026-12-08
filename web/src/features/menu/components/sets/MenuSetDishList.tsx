"use client";

import { BowlIcon } from "@/components/icons";
import { MediaImage } from "@/components/ui/MediaImage";
import { formatMoney } from "@/lib/format";
import type { MediaKey } from "@/lib/media";

export type CourseDish = {
  id: string;
  name: string;
  description: string;
  price: number;
  imageKey?: MediaKey;
  imageUrl?: string;
};

/** Dishes of one category, in the order they are served. */
export type DishCourse = {
  id: string;
  name: string;
  dishes: readonly CourseDish[];
};

/** Every dish of a set with photo, description and price, grouped by course. */
export function MenuSetDishList({
  courses,
}: {
  courses: readonly DishCourse[];
}) {
  return (
    <div className="set-dishes">
      {courses
        .filter((course) => course.dishes.length > 0)
        .map((course) => (
          <section key={course.id} className="set-dishes-course">
            <h4>
              {course.name}
              <span>{course.dishes.length} món</span>
            </h4>
            <ul>
              {course.dishes.map((dish) => (
                <li key={dish.id} className="set-dish">
                  <span className="set-dish-photo">
                    <MediaImage
                      imageKey={dish.imageKey}
                      src={dish.imageUrl}
                      alt={dish.name}
                      sizes="72px"
                      fallback={<BowlIcon size={24} />}
                    />
                  </span>
                  <span className="set-dish-text">
                    <b>{dish.name}</b>
                    {dish.description ? (
                      <small>{dish.description}</small>
                    ) : null}
                  </span>
                  <span className="set-dish-price">
                    {formatMoney(dish.price)}
                    <small>/ bàn</small>
                  </span>
                </li>
              ))}
            </ul>
          </section>
        ))}
    </div>
  );
}
