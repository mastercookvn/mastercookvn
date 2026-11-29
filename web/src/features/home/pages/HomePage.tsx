import { FeaturedDishes } from "../components/featured/FeaturedDishes";
import { FeaturedMenuSets } from "../components/featured/FeaturedMenuSets";
import { BookingGuide } from "../components/guide/BookingGuide";
import { CallToActionBanner } from "../components/guide/CallToActionBanner";
import { EventTypeList } from "../components/guide/EventTypeList";
import { HeroSection } from "../components/hero/HeroSection";
import { ServiceJourney } from "../components/journey/ServiceJourney";

export function HomePage() {
  return (
    <>
      <HeroSection />
      <FeaturedMenuSets />
      <ServiceJourney />
      <FeaturedDishes />
      <BookingGuide />
      <EventTypeList />
      <CallToActionBanner />
    </>
  );
}
